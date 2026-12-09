package es.minacionalidad.app

import es.minacionalidad.app.logica.escolherVariante
import es.minacionalidad.app.logica.varianteDoId
import org.junit.Assert.assertEquals
import org.junit.Test

class AssessoriaTest {
    // Mesmos resultados do site (web/src/telas.tsx, varianteDoId): a pessoa vê a mesma versão nos dois
    @Test fun sorteioIgualAoSite() {
        assertEquals("b", varianteDoId("3f1c2a90-1111-4c4c-9a9a-0123456789ab"))
        assertEquals("a", varianteDoId("00000000-0000-0000-0000-000000000000"))
        assertEquals("b", varianteDoId("anonimo"))
    }

    @Test fun semNumeroTodoMundoVeA() {
        assertEquals("a", escolherVariante("teste", "", "3f1c2a90-1111-4c4c-9a9a-0123456789ab"))
        assertEquals("a", escolherVariante("b", "  ", "x"))
    }

    @Test fun painelEscolheVersaoFixa() {
        assertEquals("b", escolherVariante("b", "34600000000", "00000000-0000-0000-0000-000000000000"))
        assertEquals("a", escolherVariante("a", "34600000000", "3f1c2a90-1111-4c4c-9a9a-0123456789ab"))
        assertEquals("b", escolherVariante("teste", "34600000000", "3f1c2a90-1111-4c4c-9a9a-0123456789ab"))
    }
}
