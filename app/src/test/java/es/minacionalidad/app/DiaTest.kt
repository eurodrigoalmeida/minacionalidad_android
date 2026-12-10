package es.minacionalidad.app

import es.minacionalidad.app.logica.Banco
import es.minacionalidad.app.logica.DataEspecial
import es.minacionalidad.app.logica.Lang
import es.minacionalidad.app.logica.Pergunta
import es.minacionalidad.app.logica.motivoDoDia
import es.minacionalidad.app.logica.perguntaDoDia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DiaTest {
    private val qs = (1..300).map { Pergunta(1000 + it, "q$it", listOf("a", "b", "c"), 0) }
    private val rei = DataEspecial(1069, mapOf(Lang.PT to "Aniversário do rei", Lang.ES to "Cumpleaños del rey", Lang.EN to "King's birthday"))
    private val banco = Banco(qs, emptyMap(), mapOf("01-30" to rei, "02-01" to DataEspecial(9999, emptyMap())))

    @Test fun dataEspecialEscolheAPergunta() {
        val d = LocalDate.of(2027, 1, 30)
        assertEquals(1069, perguntaDoDia(banco, d).id)
        assertEquals("Cumpleaños del rey", motivoDoDia(banco, Lang.ES, d))
    }

    @Test fun diaComumUsaRodizioIgualAoSite() {
        val d = LocalDate.of(2026, 12, 11)
        // site: QS[floor(Date.parse('2026-12-11')/86400000) % 300]
        assertEquals(qs[(d.toEpochDay() % 300).toInt()].id, perguntaDoDia(banco, d).id)
        assertNull(motivoDoDia(banco, Lang.PT, d))
    }

    @Test fun dataComPerguntaQueNaoExisteCaiNoRodizio() {
        val d = LocalDate.of(2027, 2, 1)
        assertEquals(qs[(d.toEpochDay() % 300).toInt()].id, perguntaDoDia(banco, d).id)
        assertNull(motivoDoDia(banco, Lang.PT, d))
    }
}
