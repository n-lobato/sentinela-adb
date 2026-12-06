package io.github.nlobato.sentinela.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassificadorTest {

    private val menu = ServicoAcessibilidade(
        componente = "com.android.systemui.accessibility.accessibilitymenu/com.android.systemui.accessibility.accessibilitymenu.AccessibilityMenuService",
        pacote = "com.android.systemui.accessibility.accessibilitymenu",
        rotulo = "Menu de acessibilidade",
        sistema = true,
    )
    private val suspeito = ServicoAcessibilidade(
        componente = "com.falso.chrome/com.falso.chrome.Servico",
        pacote = "com.falso.chrome",
        rotulo = "Chrome",
        sistema = false,
    )
    private val desconhecido = ServicoAcessibilidade(
        componente = "com.sem.info/com.sem.info.Servico",
        pacote = "com.sem.info",
        rotulo = null,
        sistema = null,
    )

    @Test
    fun servicoForaDaListaEhNovo() {
        val c = Classificador.classificar(listOf(menu, suspeito), setOf(menu.componente))
        assertEquals(listOf(menu), c.permitidos)
        assertEquals(listOf(suspeito), c.novos)
    }

    @Test
    fun listaComFormaCurtaReconheceFormaCompleta() {
        val c = Classificador.classificar(
            listOf(menu),
            setOf("com.android.systemui.accessibility.accessibilitymenu/.AccessibilityMenuService"),
        )
        assertTrue(c.novos.isEmpty())
    }

    @Test
    fun listaVaziaTornaTudoNovo() {
        val c = Classificador.classificar(listOf(menu, suspeito), emptySet())
        assertEquals(2, c.novos.size)
    }

    @Test
    fun propostaAceitaSistemaEPedeConfirmacaoDoResto() {
        val p = Classificador.propostaInicial(listOf(menu, suspeito, desconhecido))
        assertEquals(listOf(menu), p.aceitosAutomaticamente)
        // Origem desconhecida não é aceita sozinha.
        assertEquals(listOf(suspeito, desconhecido), p.paraConfirmar)
    }
}
