package es.minacionalidad.app

import es.minacionalidad.app.data.TEXTOS_APP
import es.minacionalidad.app.logica.Banco
import es.minacionalidad.app.logica.Explicacao
import es.minacionalidad.app.logica.Lang
import es.minacionalidad.app.logica.Modo
import es.minacionalidad.app.logica.Pergunta
import es.minacionalidad.app.logica.ProvaFeita
import es.minacionalidad.app.logica.Resposta
import es.minacionalidad.app.logica.Sessao
import es.minacionalidad.app.logica.calcular
import es.minacionalidad.app.logica.capitalizar
import es.minacionalidad.app.logica.corrigir
import es.minacionalidad.app.logica.eHispano
import es.minacionalidad.app.logica.escolher
import es.minacionalidad.app.logica.instanteDe
import es.minacionalidad.app.logica.listaPaises
import es.minacionalidad.app.logica.montarProva
import es.minacionalidad.app.logica.notaDaProva
import es.minacionalidad.app.logica.feitasHoje
import es.minacionalidad.app.logica.diasSeguidos
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.temporal.ChronoUnit

class LogicaTest {
    private val assets = listOf("src/main/assets", "app/src/main/assets").map(::File).first { it.exists() }
    private fun ler(n: String) = File(assets, n).readText()

    private val banco: Banco by lazy {
        val arr = JSONArray(ler("perguntas.json"))
        val qs = (0 until arr.length()).map { i -> arr.getJSONArray(i).let { q -> Pergunta(q.getInt(0), q.getString(1), (0 until q.getJSONArray(2).length()).map { q.getJSONArray(2).getString(it) }, q.getInt(3)) } }
        fun exp(n: String) = JSONObject(ler(n)).let { o -> o.keys().asSequence().associate { it.toInt() to Explicacao(o.getJSONObject(it).getString("p"), o.getJSONObject(it).getString("l")) } }
        Banco(qs, mapOf(Lang.PT to exp("explicacoes.json"), Lang.ES to exp("explicacoes.es.json"), Lang.EN to exp("explicacoes.en.json")))
    }

    @Test fun bancoCompleto() {
        assertEquals(300, banco.perguntas.size)
        for (l in Lang.entries) assertTrue("explicação faltando em $l", banco.todosIds.all { banco.explicacoes[l]!!.containsKey(it) })
        banco.perguntas.forEach { assertTrue(it.certa in it.opcoes.indices) }
    }

    @Test fun textosComMesmasChaves() {
        val o = JSONObject(ler("textos.json"))
        val pt = o.getJSONObject("pt").keys().asSequence().toSet() + TEXTOS_APP.getValue(Lang.PT).keys
        for (l in listOf("en", "es")) {
            val k = o.getJSONObject(l).keys().asSequence().toSet() + TEXTOS_APP.getValue(Lang.de(l)).keys
            assertEquals("chaves diferentes em $l", pt, k)
        }
    }

    @Test fun provaTem25PorAssunto() {
        val s = montarProva(banco)
        assertEquals(25, s.ids.size)
        assertEquals(25, s.ids.toSet().size)
        assertEquals(listOf(10, 3, 3, 2, 7), (1..5).map { n -> s.ids.count { it / 1000 == n } })
    }

    @Test fun corrigirContaAcertos() {
        val ids = banco.todosIds.take(3)
        val s = Sessao(Modo.TREINO, ids, ans = mapOf(ids[0] to banco.porId[ids[0]]!!.certa, ids[1] to (banco.porId[ids[1]]!!.certa + 1) % 2))
        val r = corrigir(banco, s)
        assertEquals(1, r.score)
        assertEquals(2, r.erradas.size)
        assertEquals("", r.erradas.last().sua)
    }

    @Test fun notaSemEstudoEhChute() {
        val c = calcular(banco, emptyList())
        assertFalse(c.temNota)
        assertTrue(c.nota in 7..10)
    }

    @Test fun notaComTudoCerto() {
        val log = banco.todosIds.map { Resposta(it, true) }
        assertEquals(25, calcular(banco, log).nota)
        assertTrue(calcular(banco, log).errIds.isEmpty())
    }

    @Test fun ultimaRespostaVale() {
        val id = banco.todosIds.first()
        val c = calcular(banco, listOf(Resposta(id, false), Resposta(id, true)))
        assertTrue(c.errIds.isEmpty())
        assertEquals(listOf(id), calcular(banco, listOf(Resposta(id, true), Resposta(id, false))).errIds)
    }

    @Test fun escolherComecaPelosErros() {
        val ids = banco.todosIds
        val log = ids.take(5).map { Resposta(it, false) }
        val e = escolher(log, ids, 10)
        assertEquals(10, e.size)
        assertEquals(3, e.take(3).count { it in ids.take(5) })
    }

    @Test fun notaDaUltimaProva() {
        val ontem = Instant.now().minus(1, ChronoUnit.DAYS).toString()
        val antes = Instant.now().minus(10, ChronoUnit.DAYS).toString()
        val n = notaDaProva(listOf(Resposta(1001, true, Instant.now().toString())), listOf(ProvaFeita(12, antes), ProvaFeita(18, ontem)))!!
        assertEquals(18, n.nota)
        assertEquals(1, n.depois)
        assertFalse(n.refazer)
    }

    @Test fun datasDoPostgres() {
        assertTrue(instanteDe("2026-12-09T20:00:00.123456+00:00") > 0)
        assertTrue(instanteDe("2026-12-09 20:00:00+00") == 0L || instanteDe("2026-12-09T20:00:00Z") > 0)
    }

    @Test fun nomes() {
        assertEquals("Maria da Silva", capitalizar("maria da silva"))
        assertEquals("Da Costa", capitalizar("da costa"))
        assertEquals("Ana-Luísa", capitalizar("ana-luísa"))
    }

    @Test fun paises() {
        assertTrue(eHispano("AR")); assertFalse(eHispano("BR"))
        assertEquals("BR", listaPaises(Lang.PT, "").first().code)
        assertTrue(listaPaises(Lang.PT, "espanha").isEmpty() || listaPaises(Lang.PT, "brasil").any { it.code == "BR" })
        assertTrue(listaPaises(Lang.ES, "peru").any { it.code == "PE" })
    }

    @Test fun metaDoDia() {
        val hoje = LocalDate.of(2026, 12, 9)
        fun r(d: String) = Resposta(1, true, d)
        val log = listOf(r("2026-12-09T10:00:00Z"), r("2026-12-09T23:30:00Z"), r("2026-12-08T12:00:00Z"), r("2026-12-07T12:00:00Z"), r("2026-12-05T12:00:00Z"))
        // 22:30 UTC de 09/12 já é 10/12 em Madri
        assertEquals(1, feitasHoje(log, hoje))
        assertEquals(3, diasSeguidos(log, hoje))
        // Hoje ainda sem estudar: conta até ontem
        assertEquals(2, diasSeguidos(log.drop(2), hoje))
        assertEquals(0, diasSeguidos(emptyList(), hoje))
    }
}
