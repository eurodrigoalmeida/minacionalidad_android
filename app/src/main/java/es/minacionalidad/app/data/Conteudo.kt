package es.minacionalidad.app.data

import android.content.Context
import es.minacionalidad.app.logica.Banco
import es.minacionalidad.app.logica.DataEspecial
import es.minacionalidad.app.logica.Explicacao
import es.minacionalidad.app.logica.Lang
import es.minacionalidad.app.logica.Pergunta
import org.json.JSONArray
import org.json.JSONObject

/**
 * Perguntas, explicações e textos vêm dos mesmos arquivos do site (pasta assets).
 * Para atualizar: copiar de minacionalidad/web/src/data e rodar ferramentas/exportar-textos.ts (ver README).
 */
object Conteudo {
    @Volatile private var banco: Banco? = null
    @Volatile private var textos: Map<Lang, Map<String, String>>? = null

    fun banco(ctx: Context): Banco = banco ?: synchronized(this) {
        banco ?: carregarBanco(ctx).also { banco = it }
    }

    fun textos(ctx: Context): Map<Lang, Map<String, String>> = textos ?: synchronized(this) {
        textos ?: carregarTextos(ctx).also { textos = it }
    }

    private fun ler(ctx: Context, nome: String) = ctx.assets.open(nome).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun carregarBanco(ctx: Context): Banco {
        val arr = JSONArray(ler(ctx, "perguntas.json"))
        val qs = (0 until arr.length()).map { i ->
            val q = arr.getJSONArray(i)
            val ops = q.getJSONArray(2)
            Pergunta(q.getInt(0), q.getString(1), (0 until ops.length()).map { ops.getString(it) }, q.getInt(3))
        }
        val exp = mapOf(
            Lang.PT to lerExp(ctx, "explicacoes.json"),
            Lang.ES to lerExp(ctx, "explicacoes.es.json"),
            Lang.EN to lerExp(ctx, "explicacoes.en.json"),
        )
        return Banco(qs, exp, lerDatas(ctx))
    }

    private fun lerDatas(ctx: Context): Map<String, DataEspecial> {
        val o = JSONObject(ler(ctx, "datas.json"))
        return o.keys().asSequence().associateWith { k ->
            val d = o.getJSONObject(k)
            DataEspecial(d.getInt("id"), Lang.entries.associateWith { d.optString(it.codigo) })
        }
    }

    private fun lerExp(ctx: Context, nome: String): Map<Int, Explicacao> {
        val o = JSONObject(ler(ctx, nome))
        val m = HashMap<Int, Explicacao>()
        for (k in o.keys()) {
            val e = o.getJSONObject(k)
            m[k.toInt()] = Explicacao(e.optString("p"), e.optString("l"))
        }
        return m
    }

    private fun carregarTextos(ctx: Context): Map<Lang, Map<String, String>> {
        val o = JSONObject(ler(ctx, "textos.json"))
        return Lang.entries.associateWith { l ->
            val d = o.getJSONObject(l.codigo)
            d.keys().asSequence().associateWith { d.getString(it) } + (TEXTOS_APP[l] ?: emptyMap())
        }
    }
}
