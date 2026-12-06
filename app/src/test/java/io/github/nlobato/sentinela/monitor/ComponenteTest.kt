package io.github.nlobato.sentinela.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComponenteTest {

    // Textos exatos do relatório do Motorola G7 Power (Android 15), 06/12/2026.
    private val porSettings =
        "com.android.systemui.accessibility.accessibilitymenu/com.android.systemui.accessibility.accessibilitymenu.AccessibilityMenuService"
    private val porManager =
        "com.android.systemui.accessibility.accessibilitymenu/.AccessibilityMenuService"

    @Test
    fun formaCurtaEFormaCompletaSaoOMesmoServico() {
        assertEquals(Componente.normalizar(porSettings), Componente.normalizar(porManager))
        assertTrue(Componente.mesmoServico(porSettings, porManager))
    }

    @Test
    fun formaCompletaNaoMuda() {
        assertEquals(porSettings, Componente.normalizar(porSettings))
    }

    @Test
    fun classeEmOutroPacoteNaoMuda() {
        assertEquals("app.exemplo/outro.pacote.Servico", Componente.normalizar("app.exemplo/outro.pacote.Servico"))
    }

    @Test
    fun espacosNasPontasSaoIgnorados() {
        assertEquals("a.b/a.b.C", Componente.normalizar("  a.b/.C \n"))
    }

    @Test
    fun servicosDiferentesNaoSeConfundem() {
        assertFalse(Componente.mesmoServico("a.b/.Um", "a.b/.Dois"))
        assertFalse(Componente.mesmoServico("a.b/.Um", "c.d/.Um"))
    }

    @Test
    fun formatosInvalidosDevolvemNull() {
        assertNull(Componente.normalizar(""))
        assertNull(Componente.normalizar("sem-barra"))
        assertNull(Componente.normalizar("/so.classe"))
        assertNull(Componente.normalizar("so.pacote/"))
        assertFalse(Componente.mesmoServico("sem-barra", "sem-barra"))
    }

    @Test
    fun pacoteEhExtraidoDasDuasFormas() {
        assertEquals("com.android.systemui.accessibility.accessibilitymenu", Componente.pacote(porManager))
        assertEquals("com.android.systemui.accessibility.accessibilitymenu", Componente.pacote(porSettings))
    }
}
