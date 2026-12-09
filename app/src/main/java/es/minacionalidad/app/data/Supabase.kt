package es.minacionalidad.app.data

import android.content.Context
import android.content.SharedPreferences
import es.minacionalidad.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cliente pequeno do Supabase (Auth, banco e funções) feito só com o que o Android já tem.
 * Sem bibliotecas grandes: o app fica leve para celular antigo.
 * Fala com o MESMO projeto do site (qfnmjoxzxuojgqgqslxo) e as mesmas tabelas.
 */
class SupabaseErro(val status: Int, val codigo: String, msg: String) : Exception(msg)
class SemInternet(causa: Throwable) : IOException("sem internet", causa)

data class Sessao(
    val accessToken: String,
    val refreshToken: String,
    val expiraEm: Long, // segundos (epoch)
    val userId: String,
    val email: String,
    val metadados: JSONObject,
)

class Supabase(ctx: Context) {
    private val url = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val chave = BuildConfig.SUPABASE_KEY
    private val prefs: SharedPreferences = ctx.getSharedPreferences("minac.sessao", Context.MODE_PRIVATE)
    private val trava = Mutex()

    @Volatile var sessao: Sessao? = lerSessao()
        private set

    // ---------- Auth ----------

    /** Entra com o id_token do Google (Credential Manager). nonce = o valor cru, antes do hash. */
    suspend fun entrarComGoogle(idToken: String, nonce: String?): Sessao {
        val corpo = JSONObject().put("provider", "google").put("id_token", idToken)
        if (nonce != null) corpo.put("nonce", nonce)
        return guardar(http("POST", "/auth/v1/token?grant_type=id_token", corpo.toString(), autenticado = false) as JSONObject)
    }

    suspend fun entrarComEmail(email: String, senha: String): Sessao {
        val corpo = JSONObject().put("email", email).put("password", senha)
        return guardar(http("POST", "/auth/v1/token?grant_type=password", corpo.toString(), autenticado = false) as JSONObject)
    }

    /** Cria a conta já confirmada pela função criar-conta (a mesma do site) e entra. */
    suspend fun criarContaEmail(email: String, senha: String): Sessao {
        val corpo = JSONObject().put("email", email).put("password", senha)
        http("POST", "/functions/v1/criar-conta", corpo.toString(), autenticado = false)
        return entrarComEmail(email, senha)
    }

    suspend fun sair() {
        try { if (sessao != null) http("POST", "/auth/v1/logout?scope=local", "{}") } catch (_: Exception) { /* sai mesmo sem internet */ }
        limpar()
    }

    fun limpar() {
        sessao = null
        prefs.edit().clear().apply()
    }

    private suspend fun renovar(): Sessao? = trava.withLock {
        val s = sessao ?: return null
        if (s.expiraEm - agoraSeg() > 60) return s
        val corpo = JSONObject().put("refresh_token", s.refreshToken).toString()
        return try {
            guardar(httpBruto("POST", "/auth/v1/token?grant_type=refresh_token", corpo, null) as JSONObject)
        } catch (e: SupabaseErro) {
            // refresh inválido: a pessoa precisa entrar de novo
            if (e.status in 400..499) limpar()
            null
        }
    }

    private fun guardar(o: JSONObject): Sessao {
        val user = o.getJSONObject("user")
        val expira = if (o.has("expires_at")) o.getLong("expires_at") else agoraSeg() + o.optLong("expires_in", 3600)
        val s = Sessao(
            o.getString("access_token"), o.getString("refresh_token"), expira,
            user.getString("id"), user.optString("email"), user.optJSONObject("user_metadata") ?: JSONObject(),
        )
        sessao = s
        prefs.edit()
            .putString("access", s.accessToken).putString("refresh", s.refreshToken).putLong("expira", s.expiraEm)
            .putString("uid", s.userId).putString("email", s.email).putString("meta", s.metadados.toString())
            .apply()
        return s
    }

    private fun lerSessao(): Sessao? {
        val a = prefs.getString("access", null) ?: return null
        val r = prefs.getString("refresh", null) ?: return null
        val uid = prefs.getString("uid", null) ?: return null
        val meta = try { JSONObject(prefs.getString("meta", "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
        return Sessao(a, r, prefs.getLong("expira", 0), uid, prefs.getString("email", "") ?: "", meta)
    }

    // ---------- Banco (PostgREST) ----------

    suspend fun select(tabela: String, query: String): JSONArray = http("GET", "/rest/v1/$tabela?$query", null) as JSONArray

    /** Lê tudo, de 1000 em 1000 (o Supabase devolve no máximo 1000 linhas por vez). */
    suspend fun selectTudo(tabela: String, query: String): JSONArray {
        val tudo = JSONArray()
        var desde = 0
        while (true) {
            val parte = select(tabela, "$query&limit=1000&offset=$desde")
            for (i in 0 until parte.length()) tudo.put(parte.get(i))
            if (parte.length() < 1000) break
            desde += 1000
        }
        return tudo
    }

    suspend fun insert(tabela: String, linhas: Any) { http("POST", "/rest/v1/$tabela", linhas.toString(), extra = mapOf("Prefer" to "return=minimal")) }
    /** Insere ou atualiza só as colunas enviadas (o HttpURLConnection não faz PATCH). */
    suspend fun upsert(tabela: String, linha: JSONObject, conflito: String = "id") {
        http("POST", "/rest/v1/$tabela?on_conflict=$conflito", linha.toString(), extra = mapOf("Prefer" to "resolution=merge-duplicates,return=minimal"))
    }
    suspend fun delete(tabela: String, filtro: String) { http("DELETE", "/rest/v1/$tabela?$filtro", null, extra = mapOf("Prefer" to "return=minimal")) }
    suspend fun rpc(funcao: String, args: JSONObject = JSONObject()): Any? = http("POST", "/rest/v1/rpc/$funcao", args.toString())

    /**
     * Chaves liga/desliga do painel: qualquer um lê, mesmo sem login.
     * Cada chave tem valor por plataforma; o app usa a coluna "android" (e "enabled" se ela ainda não existir).
     */
    suspend fun flags(): Map<String, Boolean> {
        val arr = http("GET", "/rest/v1/feature_flags?select=*", null, autenticado = false) as JSONArray
        return (0 until arr.length()).associate { i ->
            val o = arr.getJSONObject(i)
            val valor = if (o.has("android") && !o.isNull("android")) o.getBoolean("android") else o.getBoolean("enabled")
            o.getString("key") to valor
        }
    }

    fun urlAudio(id: Int) = "$url/storage/v1/object/public/audios/perguntas/$id.mp3"

    // ---------- HTTP ----------

    private suspend fun http(metodo: String, caminho: String, corpo: String?, autenticado: Boolean = true, extra: Map<String, String> = emptyMap()): Any? {
        val token = if (autenticado) (renovar() ?: throw SupabaseErro(401, "sem_sessao", "sem sessão")).accessToken else null
        return try {
            httpBruto(metodo, caminho, corpo, token, extra)
        } catch (e: SupabaseErro) {
            // token recusado: tenta renovar uma vez
            if (autenticado && e.status == 401 && sessao != null) {
                sessao = sessao!!.copy(expiraEm = 0)
                val novo = renovar() ?: throw e
                httpBruto(metodo, caminho, corpo, novo.accessToken, extra)
            } else throw e
        }
    }

    private suspend fun httpBruto(metodo: String, caminho: String, corpo: String?, token: String?, extra: Map<String, String> = emptyMap()): Any? =
        withContext(Dispatchers.IO) {
            val c = try { URL(url + caminho).openConnection() as HttpURLConnection } catch (e: IOException) { throw SemInternet(e) }
            try {
                c.connectTimeout = 15000
                c.readTimeout = 20000
                c.requestMethod = metodo
                c.setRequestProperty("apikey", chave)
                c.setRequestProperty("Accept", "application/json")
                if (token != null) c.setRequestProperty("Authorization", "Bearer $token")
                extra.forEach { (k, v) -> c.setRequestProperty(k, v) }
                if (corpo != null) {
                    c.doOutput = true
                    c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    c.outputStream.use { it.write(corpo.toByteArray(Charsets.UTF_8)) }
                }
                val status = c.responseCode
                val texto = (if (status >= 400) c.errorStream else c.inputStream)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (status >= 400) {
                    val o = try { JSONObject(texto) } catch (_: Exception) { JSONObject() }
                    val cod = o.optString("error_code").ifEmpty { o.optString("code") }.ifEmpty { o.optString("error") }
                    val msg = o.optString("msg").ifEmpty { o.optString("message") }.ifEmpty { o.optString("error_description") }.ifEmpty { texto.take(200) }
                    throw SupabaseErro(status, cod, msg)
                }
                val t = texto.trim()
                when {
                    t.isEmpty() -> null
                    t.startsWith("[") -> JSONArray(t)
                    t.startsWith("{") -> JSONObject(t)
                    else -> t
                }
            } catch (e: SupabaseErro) {
                throw e
            } catch (e: IOException) {
                throw SemInternet(e)
            } finally {
                c.disconnect()
            }
        }

    private fun agoraSeg() = System.currentTimeMillis() / 1000
}
