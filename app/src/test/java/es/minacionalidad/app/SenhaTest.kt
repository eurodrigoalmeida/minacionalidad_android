package es.minacionalidad.app

import es.minacionalidad.app.logica.senhaForte
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SenhaTest {
    // Mesmas regras do Supabase Auth (min 8 + minúscula, maiúscula e número, só ASCII)
    @Test fun regras() {
        assertTrue(senhaForte("Abcdefg1"))
        assertFalse(senhaForte("abcdefgh"))
        assertFalse(senhaForte("Abcdefgh"))
        assertFalse(senhaForte("ABCDEFG1"))
        assertFalse(senhaForte("Abc1"))
        assertFalse(senhaForte("ÁBCDEFg1".replace("g", "é"))) // acento não conta como minúscula
        assertFalse(senhaForte("Aa1" + "x".repeat(70)))
    }
}
