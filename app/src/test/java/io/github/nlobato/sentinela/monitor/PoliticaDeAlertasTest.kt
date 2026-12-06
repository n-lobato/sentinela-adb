package io.github.nlobato.sentinela.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PoliticaDeAlertasTest {

    private val menu = ServicoAcessibilidade(
        componente = "com.android.systemui.accessibility.accessibilitymenu/com.android.systemui.accessibility.accessibilitymenu.AccessibilityMenuService",
        pacote = "com.android.systemui.accessibility.accessibilitymenu",
        rotulo = "Menu de acessibilidade",
        sistema = true,
    )
    private val falsoChrome = ServicoAcessibilidade(
        componente = "com.falso.chrome/.Servico",
        pacote = "com.falso.chrome",
        rotulo = "Chrome",
        sistema = false,
    )

    private fun decidir(vararg m: Mudanca, permitidos: Set<String> = emptySet(), silenciados: Set<TipoMudanca> = emptySet()) =
        PoliticaDeAlertas.decidir(m.toList(), permitidos, silenciados)

    @Test
    fun depuracaoWifiLigadaEhAlertaAltoSemSilenciar() {
        val a = decidir(Mudanca(TipoMudanca.DEPURACAO_WIFI, true)).single()
        assertEquals(Prioridade.ALTA, a.prioridade)
        assertNull(a.silenciavel)
        assertEquals(Destino.DESENVOLVEDOR, a.destino)
    }

    @Test
    fun desligarNaoGeraAlerta() {
        assertTrue(decidir(
            Mudanca(TipoMudanca.DEPURACAO_WIFI, false),
            Mudanca(TipoMudanca.OPCOES_DESENVOLVEDOR, false),
            Mudanca(TipoMudanca.DEPURACAO_USB, false),
            Mudanca(TipoMudanca.SERVICO_DESATIVADO, false, menu),
        ).isEmpty())
    }

    @Test
    fun servicoForaDaListaEhAlertaAltoComNome() {
        val a = decidir(Mudanca(TipoMudanca.SERVICO_ATIVADO, true, falsoChrome)).single()
        assertEquals(Prioridade.ALTA, a.prioridade)
        assertNull(a.silenciavel)
        assertEquals(Destino.ACESSIBILIDADE, a.destino)
        assertTrue(a.texto.contains("\"Chrome\""))
    }

    @Test
    fun servicoNaListaNaoGeraAlertaMesmoEmFormaCurta() {
        val curto = "com.android.systemui.accessibility.accessibilitymenu/.AccessibilityMenuService"
        assertTrue(decidir(Mudanca(TipoMudanca.SERVICO_ATIVADO, true, menu), permitidos = setOf(curto)).isEmpty())
    }

    @Test
    fun opcoesDoDesenvolvedorSaoNormaisESilenciaveis() {
        val a = decidir(Mudanca(TipoMudanca.OPCOES_DESENVOLVEDOR, true)).single()
        assertEquals(Prioridade.NORMAL, a.prioridade)
        assertEquals(TipoMudanca.OPCOES_DESENVOLVEDOR, a.silenciavel)
    }

    @Test
    fun silenciadoNaoGeraAlertaMasWifiContinua() {
        val alertas = decidir(
            Mudanca(TipoMudanca.OPCOES_DESENVOLVEDOR, true),
            Mudanca(TipoMudanca.DEPURACAO_USB, true),
            Mudanca(TipoMudanca.DEPURACAO_WIFI, true),
            silenciados = setOf(TipoMudanca.OPCOES_DESENVOLVEDOR, TipoMudanca.DEPURACAO_USB),
        )
        assertEquals(listOf("wifi"), alertas.map { it.chave })
    }

    @Test
    fun acessibilidadeGeralNaoDuplicaOAlertaDoServico() {
        val alertas = decidir(
            Mudanca(TipoMudanca.ACESSIBILIDADE_GERAL, true),
            Mudanca(TipoMudanca.SERVICO_ATIVADO, true, falsoChrome),
        )
        assertEquals(1, alertas.size)
    }

    @Test
    fun chaveDoServicoIgualNasDuasFormas() {
        val completo = falsoChrome.copy(componente = "com.falso.chrome/com.falso.chrome.Servico")
        val a = decidir(Mudanca(TipoMudanca.SERVICO_ATIVADO, true, falsoChrome)).single()
        val b = decidir(Mudanca(TipoMudanca.SERVICO_ATIVADO, true, completo)).single()
        assertEquals(a.chave, b.chave)
    }
}
