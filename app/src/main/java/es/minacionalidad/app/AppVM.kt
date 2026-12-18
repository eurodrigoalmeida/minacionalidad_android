package es.minacionalidad.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import es.minacionalidad.app.data.Audio
import es.minacionalidad.app.data.Conteudo
import es.minacionalidad.app.data.Push
import es.minacionalidad.app.data.SemInternet
import es.minacionalidad.app.data.Supabase
import es.minacionalidad.app.data.SupabaseErro
import es.minacionalidad.app.logica.Banco
import es.minacionalidad.app.logica.Lang
import es.minacionalidad.app.logica.Modo
import es.minacionalidad.app.logica.ProvaFeita
import es.minacionalidad.app.logica.Resposta
import es.minacionalidad.app.logica.Resultado
import es.minacionalidad.app.logica.Sessao
import es.minacionalidad.app.logica.agoraIso
import es.minacionalidad.app.logica.calcular
import es.minacionalidad.app.logica.corrigir
import es.minacionalidad.app.logica.escolher
import es.minacionalidad.app.logica.montarProva
import es.minacionalidad.app.logica.perguntaDoDia
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

data class Perfil(val nome: String = "", val nac: String = "", val idioma: Lang = Lang.ES, val dataProva: String = "", val meta: Int = 20)

enum class Estado { CARREGANDO, FORA, DENTRO }

enum class Tela { INICIO, ASSUNTOS, PERGUNTA, RESULTADO, ERROS, EVOLUCAO, AJUDA, CONTA, DADOS, PRIVACIDADE, FONTES }

/** Recursos que só aparecem depois de ligados no painel (igual ao site). */
private val DESLIGADOS_ATE_LIGAR = setOf("ajuda", "assinatura", "lembrete", "login_google", "login_apple", "instalar_app", "ouvir")

/**
 * Estado do app (o mesmo papel do store.tsx do site).
 * Cadastro é obrigatório: sem sessão, só aparece o login.
 */
class AppVM(app: Application) : AndroidViewModel(app) {
    private val ctx: Context get() = getApplication()
    val sb = Supabase(app)
    val banco: Banco by lazy { Conteudo.banco(app) }
    val audio = Audio(app)
    private val prefs = app.getSharedPreferences("minac.app", Context.MODE_PRIVATE)

    var estado by mutableStateOf(Estado.CARREGANDO); private set
    var perfil by mutableStateOf(Perfil(idioma = Lang.de(prefs.getString("idioma", null))))
        private set
    var lang by mutableStateOf(perfil.idioma); private set
    var log by mutableStateOf<List<Resposta>>(emptyList()); private set
    var history by mutableStateOf<List<ProvaFeita>>(emptyList()); private set
    var flags by mutableStateOf(lerFlags()); private set
    var toast by mutableStateOf<String?>(null); private set
    var erroCarregar by mutableStateOf(false); private set

    // Navegação
    var tela by mutableStateOf(Tela.INICIO); private set
    private val pilha = ArrayDeque<Tela>()
    var sessao by mutableStateOf<Sessao?>(null)
    var resultado by mutableStateOf<Resultado?>(null); private set

    val email: String get() = sb.sessao?.email ?: ""
    val foto: String get() {
        val m = sb.sessao?.metadados ?: return ""
        val u = m.optString("avatar_url").ifEmpty { m.optString("picture") }
        return if (u.startsWith("https://")) u.replace(Regex("=s\\d+-c$"), "=s200-c") else ""
    }

    private val filaTrava = Mutex()
    private var toastJob: Job? = null

    init {
        viewModelScope.launch { carregarFlags() }
        if (sb.sessao != null) carregarConta() else estado = Estado.FORA
    }

    fun t(k: String, vararg vars: Pair<String, Any>): String {
        val d = Conteudo.textos(ctx)
        var s = d[lang]?.get(k) ?: d[Lang.PT]?.get(k) ?: k
        for ((n, v) in vars) s = s.replace("{$n}", v.toString())
        return s
    }

    /** Texto em português (o que vai para o banco nos pedidos de ajuda). */
    fun tPt(k: String): String = Conteudo.textos(ctx)[Lang.PT]?.get(k) ?: k

    fun ligado(k: String): Boolean = flags[k] ?: (k !in DESLIGADOS_ATE_LIGAR)

    fun avisar(m: String) {
        toast = m
        toastJob?.cancel()
        toastJob = viewModelScope.launch { delay(3200); toast = null }
    }

    private fun avisarErro(e: Throwable, chave: String) = avisar(if (e is SemInternet) t("semInternet") else t(chave))

    // ---------- Chaves do painel ----------

    private suspend fun carregarFlags() {
        try {
            val f = sb.flags()
            flags = f
            prefs.edit().putString("flags", JSONObject(f as Map<*, *>).toString()).apply()
        } catch (_: Exception) { /* fica com as últimas vistas */ }
    }

    private fun lerFlags(): Map<String, Boolean> = try {
        val o = JSONObject(prefs.getString("flags", "{}") ?: "{}")
        o.keys().asSequence().associateWith { o.getBoolean(it) }
    } catch (_: Exception) { emptyMap() }

    // ---------- Conta ----------

    fun aoEntrar() {
        estado = Estado.CARREGANDO
        carregarConta()
    }

    fun carregarConta() {
        viewModelScope.launch {
            val s = sb.sessao ?: run { estado = Estado.FORA; return@launch }
            erroCarregar = false
            try {
                enviarFila()
                val pr = sb.select("profiles", "select=*&id=eq.${s.userId}")
                val an = sb.selectTudo("answers", "select=question_id,correct,created_at&order=created_at.asc")
                val me = sb.selectTudo("mock_exams", "select=score,created_at&order=created_at.asc")
                val d = if (pr.length() > 0) pr.getJSONObject(0) else null
                if (d == null) sb.upsert("profiles", JSONObject().put("id", s.userId).put("idioma", lang.codigo))
                val idioma = Lang.de(d?.optString("idioma")?.takeIf { it.isNotEmpty() } ?: lang.codigo)
                var nome = d?.optStr("nome") ?: ""
                // Quem entra com Google já traz o nome: usamos o primeiro nome se o perfil ainda não tem.
                if (nome.isEmpty()) {
                    val md = s.metadados
                    val cheio = listOf("given_name", "full_name", "name").map { md.optString(it) }.firstOrNull { it.isNotBlank() }.orEmpty().trim()
                    val primeiro = cheio.split(Regex("\\s+")).firstOrNull().orEmpty()
                    if (primeiro.isNotEmpty()) {
                        nome = primeiro
                        sb.upsert("profiles", JSONObject().put("id", s.userId).put("nome", nome))
                    }
                }
                perfil = Perfil(nome, d?.optStr("nacionalidade") ?: "", idioma, d?.optStr("data_prova") ?: "", d?.optInt("meta_diaria", 20)?.takeIf { it > 0 } ?: 20)
                lang = idioma
                prefs.edit().putString("idioma", idioma.codigo).apply()
                log = (0 until an.length()).map { an.getJSONObject(it).let { r -> Resposta(r.getInt("question_id"), r.getBoolean("correct"), r.optStr("created_at")) } }
                history = (0 until me.length()).map { me.getJSONObject(it).let { r -> ProvaFeita(r.getInt("score"), r.optStr("created_at")) } }
                irRaiz(Tela.INICIO)
                estado = Estado.DENTRO
                registrarPush()
                pendente?.let { pendente = null; abrirPeloAviso(it) }
            } catch (e: SupabaseErro) {
                if (e.status == 401 || sb.sessao == null) { sb.limpar(); estado = Estado.FORA } else { erroCarregar = true; estado = Estado.DENTRO }
            } catch (e: Exception) {
                erroCarregar = true
                estado = Estado.DENTRO
            }
        }
    }

    private fun JSONObject.optStr(k: String): String? = if (isNull(k)) null else optString(k).takeIf { it.isNotEmpty() }

    fun mudarLang(l: Lang) {
        lang = l
        perfil = perfil.copy(idioma = l)
        prefs.edit().putString("idioma", l.codigo).apply()
        salvarNoBanco(JSONObject().put("idioma", l.codigo))
        registrarPush()
    }

    // ---------- Lembrete (push) ----------

    /** Recurso disponível: Firebase configurado no build e chave "lembrete" ligada para Android. */
    val pushDisponivel: Boolean get() = Push.configurado && ligado("lembrete")
    var pushLigado by mutableStateOf(Push.permitido(app)); private set

    /** Cartão "Quer um lembrete?" no Resultado: só uma vez, e só se ainda não está ligado. */
    private var oferecido by mutableStateOf(prefs.getBoolean("push.oferecido", false))
    val oferecerLembrete: Boolean get() = pushDisponivel && !pushLigado && !oferecido
    fun lembreteOferecido() { oferecido = true; prefs.edit().putBoolean("push.oferecido", true).apply() }
    /** Tela de pedir notificações (teste A/B): uma vez só, depois do perfil, se o lembrete está disponível e desligado. */
    private var telaNotifVista by mutableStateOf(prefs.getBoolean("notif.tela.v1", false))
    val mostrarPedirNotif: Boolean get() = pushDisponivel && !pushLigado && !telaNotifVista
    fun fecharPedirNotif() { telaNotifVista = true; prefs.edit().putBoolean("notif.tela.v1", true).apply() }
    fun registrarPedidoNotif(variante: String, resposta: String?) {
        viewModelScope.launch {
            try {
                sb.rpc("registrar_pedido_notif", JSONObject().put("p_variante", variante).put("p_plataforma", "android")
                    .put("p_resposta", resposta ?: JSONObject.NULL))
            } catch (_: Exception) { }
        }
    }
    fun jaPediuPermissao(): Boolean = prefs.getBoolean("push.pedido", false)
    fun marcarPedido() { prefs.edit().putBoolean("push.pedido", true).apply() }

    /** Chamado depois da resposta da permissão (ou ao voltar das configurações). */
    fun atualizarPush() {
        pushLigado = Push.permitido(ctx)
        registrarPush()
    }

    /** Guarda o celular no Supabase (função registrar_push) para receber o lembrete. */
    fun registrarPush() {
        if (!Push.configurado || !Push.permitido(ctx) || sb.sessao == null) return
        viewModelScope.launch {
            val token = Push.token() ?: return@launch
            try {
                sb.rpc("registrar_push", JSONObject()
                    .put("p_token", token)
                    .put("p_idioma", lang.codigo)
                    .put("p_plataforma", "android")
                    .put("p_fuso", java.util.TimeZone.getDefault().id))
                prefs.edit().putString("push.token", token).remove("push.enviar").apply()
            } catch (_: Exception) { prefs.edit().putBoolean("push.enviar", true).apply() }
        }
    }

    fun salvarPerfil(nome: String? = null, nac: String? = null, dataProva: String? = null, meta: Int? = null) {
        perfil = perfil.copy(nome = nome ?: perfil.nome, nac = nac ?: perfil.nac, dataProva = dataProva ?: perfil.dataProva, meta = meta ?: perfil.meta)
        val o = JSONObject()
        nome?.let { o.put("nome", it.ifEmpty { JSONObject.NULL }) }
        nac?.let { o.put("nacionalidade", it.ifEmpty { JSONObject.NULL }) }
        dataProva?.let { o.put("data_prova", it.ifEmpty { JSONObject.NULL }) }
        meta?.let { o.put("meta_diaria", it) }
        salvarNoBanco(o)
    }

    private val filaPerfil = Mutex()
    private fun salvarNoBanco(o: JSONObject) {
        val uid = sb.sessao?.userId ?: return
        viewModelScope.launch {
            // Em fila: duas trocas rápidas não chegam fora de ordem
            filaPerfil.withLock {
                try { sb.upsert("profiles", o.put("id", uid)) } catch (e: Exception) { avisarErro(e, "errSalvar") }
            }
        }
    }

    fun sair() {
        viewModelScope.launch {
            audio.parar()
            prefs.getString("push.token", null)?.let { tk ->
                try { sb.rpc("remover_push", JSONObject().put("p_token", tk)) } catch (_: Exception) { }
                prefs.edit().remove("push.token").apply()
                Push.apagarToken()
            }
            sb.sair()
            limparLocal()
        }
    }

    private fun limparLocal() {
        prefs.edit().remove("fila").apply()
        perfil = Perfil(idioma = lang); log = emptyList(); history = emptyList()
        sessao = null; resultado = null; pilha.clear(); tela = Tela.INICIO
        estado = Estado.FORA
    }

    /** Exclui a conta e tudo dela (função excluir_minha_conta no banco). */
    fun excluirConta(pronto: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                sb.rpc("excluir_minha_conta")
                sb.limpar()
                limparLocal()
                avisar(t("excluida"))
                pronto(true)
            } catch (e: Exception) {
                avisarErro(e, "errExcluir")
                pronto(false)
            }
        }
    }

    fun zerar() {
        log = emptyList(); history = emptyList()
        val uid = sb.sessao?.userId ?: return
        viewModelScope.launch {
            try {
                sb.delete("answers", "user_id=eq.$uid")
                sb.delete("mock_exams", "user_id=eq.$uid")
                avisar(t("zerado"))
            } catch (e: Exception) { avisarErro(e, "errSalvar") }
        }
    }

    // ---------- Respostas (com fila para quando a internet cai) ----------

    fun registrarResposta(id: Int, ok: Boolean, modo: Modo) {
        val at = agoraIso()
        log = log + Resposta(id, ok, at)
        gravar("answers", JSONArray().put(JSONObject().put("question_id", id).put("correct", ok).put("mode", modo.banco).put("created_at", at)))
    }

    fun registrarProva(score: Int, respostas: List<Resposta>) {
        val at = agoraIso()
        log = log + respostas.map { it.copy(at = at) }
        history = history + ProvaFeita(score, at)
        gravar("mock_exams", JSONArray().put(JSONObject().put("score", score).put("created_at", at)))
        val linhas = JSONArray()
        respostas.forEach { linhas.put(JSONObject().put("question_id", it.id).put("correct", it.ok).put("mode", "simulado").put("created_at", at)) }
        gravar("answers", linhas)
    }

    private fun gravar(tabela: String, linhas: JSONArray) {
        viewModelScope.launch {
            try { sb.insert(tabela, linhas) } catch (e: SemInternet) {
                guardarNaFila(tabela, linhas)
            } catch (e: Exception) {
                avisar(t(if (tabela == "answers") "errResposta" else "errProva"))
            }
        }
    }

    private suspend fun guardarNaFila(tabela: String, linhas: JSONArray) = filaTrava.withLock {
        val fila = try { JSONArray(prefs.getString("fila", "[]")) } catch (_: Exception) { JSONArray() }
        fila.put(JSONObject().put("tabela", tabela).put("linhas", linhas))
        prefs.edit().putString("fila", fila.toString()).apply()
    }

    private suspend fun enviarFila() = filaTrava.withLock {
        val fila = try { JSONArray(prefs.getString("fila", "[]")) } catch (_: Exception) { JSONArray() }
        if (fila.length() == 0) return@withLock
        val resto = JSONArray()
        for (i in 0 until fila.length()) {
            val o = fila.getJSONObject(i)
            try { sb.insert(o.getString("tabela"), o.getJSONArray("linhas")) } catch (e: SemInternet) { resto.put(o) } catch (_: Exception) { /* linha recusada: descarta */ }
        }
        prefs.edit().putString("fila", resto.toString()).apply()
    }

    // ---------- Navegação e sessões de estudo ----------

    // ---------- Guia do primeiro acesso ----------

    var guia by mutableStateOf(false)
    fun guiaVisto(): Boolean = prefs.getBoolean("guia.v1", false)
    fun fecharGuia() { prefs.edit().putBoolean("guia.v1", true).apply(); guia = false }
    /** "Ver o guia de novo", em Minha conta. */
    fun abrirGuia() { irRaiz(Tela.INICIO); guia = true }

    fun ir(t: Tela) {
        audio.parar()
        if (t == tela) return
        if (t == Tela.INICIO) pilha.clear() else pilha.addLast(tela)
        tela = t
    }

    private fun irRaiz(t: Tela) { pilha.clear(); tela = t }

    /** Botão voltar do Android. false = deixa o sistema fechar o app. */
    fun voltar(): Boolean {
        audio.parar()
        if (tela == Tela.INICIO) return false
        if (tela == Tela.PERGUNTA) sessao = null
        tela = pilha.removeLastOrNull()?.takeIf { it != Tela.PERGUNTA && it != Tela.RESULTADO } ?: Tela.INICIO
        return true
    }

    private fun iniciar(modo: Modo, ids: List<Int>, n: Int? = null) {
        if (ids.isEmpty()) { avisar(t("nadaRevisar")); return }
        sessao = Sessao(modo, ids, n)
        ir(Tela.PERGUNTA)
    }

    fun estudar() = iniciar(Modo.TREINO, escolher(log, banco.todosIds, 10))
    fun prova() { sessao = montarProva(banco); ir(Tela.PERGUNTA) }
    fun assunto(n: Int) = iniciar(Modo.ASSUNTO, escolher(log, banco.idsPorAssunto[n].orEmpty(), 10), n)
    fun revisarErros() = iniciar(Modo.ERROS, calcular(banco, log).errIds.shuffled().take(10))
    fun revisarDesde(id: Int) = iniciar(Modo.ERROS, listOf(id) + calcular(banco, log).errIds.filter { it != id }.shuffled().take(9))
    fun dia() = iniciar(Modo.DIA, listOf(perguntaDoDia(banco).id))

    // Notificação tocada antes de a conta carregar: guarda e abre depois
    private var pendente: String? = null

    fun abrirPeloAviso(abrir: String) {
        if (estado != Estado.DENTRO || erroCarregar) { pendente = abrir; return }
        if (abrir == "dia" && sessao == null) dia()
    }

    fun terminar() {
        val s = sessao ?: return
        sessao = null
        val r = corrigir(banco, s)
        if (s.modo == Modo.SIMULADO) registrarProva(r.score, s.ids.map { Resposta(it, s.ans[it] == banco.porId.getValue(it).certa) })
        resultado = r
        audio.parar()
        // Resultado substitui a pergunta: o voltar dele leva ao início
        pilha.clear()
        tela = Tela.RESULTADO
    }

    // ---------- Pedido de ajuda (lead) ----------

    suspend fun enviarLead(nome: String, whatsapp: String, tempo: String?, dele: String?, nota: Int?): Result<Unit> = try {
        sb.rpc("submit_lead", JSONObject()
            .put("p_kind", "ajuda").put("p_nome", nome).put("p_whatsapp", whatsapp).put("p_email", email)
            .put("p_nacionalidade", perfil.nac).put("p_tempo_espanha", tempo ?: JSONObject.NULL).put("p_dele", dele ?: JSONObject.NULL)
            .put("p_nota", nota ?: JSONObject.NULL).put("p_idioma", lang.codigo).put("p_consentimento", true))
        Result.success(Unit)
    } catch (e: Exception) { Result.failure(e) }

    override fun onCleared() { audio.fechar() }
}
