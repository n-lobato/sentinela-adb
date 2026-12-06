package io.github.nlobato.sentinela.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparadorTest {

    private val menu = ServicoAcessibilidade(
        componente = "com.android.systemui.accessibility.accessibilitymenu/com.android.systemui.accessibility.accessibilitymenu.AccessibilityMenuService",
        pacote = "com.android.systemui.accessibility.accessibilitymenu",
        rotulo = "Menu de acessibilidade",
        sistema = true,
    )

    private fun estado(
        dev: Leitura<Boolean> = Leitura.Ok(false),
        usb: Leitura<Boolean> = Leitura.Ok(false),
        wifi: Leitura<Boolean> = Leitura.Ok(false),
        acessibilidade: Leitura<Boolean> = Leitura.Ok(false),
        servicos: Leitura<List<ServicoAcessibilidade>> = Leitura.Ok(emptyList()),
        servicosManager: Leitura<List<ServicoAcessibilidade>> = Leitura.Ok(emptyList()),
    ) = EstadoDispositivo(0L, dev, usb, wifi, acessibilidade, servicos, servicosManager)

    @Test
    fun avisoDuplicadoNaoGeraMudanca() {
        // Duas leituras iguais, como acontece no segundo aviso do par.
        val a = estado(wifi = Leitura.Ok(true))
        assertTrue(Comparador.diferencas(a, a.copy(momento = 1L)).isEmpty())
    }

    @Test
    fun ligarDepuracaoWifiGeraUmaMudanca() {
        val m = Comparador.diferencas(estado(), estado(wifi = Leitura.Ok(true)))
        assertEquals(listOf(Mudanca(TipoMudanca.DEPURACAO_WIFI, true)), m)
        assertEquals("Depuração por Wi-Fi: LIGADA", m.single().descrever())
    }

    @Test
    fun ligaDesligaRapidoGeraDuasMudancas() {
        // Cada aviso relê na hora: nada escapa, ao contrário de uma janela de tempo.
        val desligado = estado()
        val ligado = estado(wifi = Leitura.Ok(true))
        val ida = Comparador.diferencas(desligado, ligado)
        val volta = Comparador.diferencas(ligado, desligado)
        assertEquals(TipoMudanca.DEPURACAO_WIFI, ida.single().tipo)
        assertEquals(false, volta.single().ligado)
    }

    @Test
    fun servicoAtivadoEDesativado() {
        val sem = estado()
        val com = estado(acessibilidade = Leitura.Ok(true), servicos = Leitura.Ok(listOf(menu)))
        val ativou = Comparador.diferencas(sem, com)
        assertTrue(ativou.any { it.tipo == TipoMudanca.SERVICO_ATIVADO && it.servico == menu })
        assertTrue(ativou.any { it.tipo == TipoMudanca.ACESSIBILIDADE_GERAL && it.ligado })
        assertEquals("Serviço de Acessibilidade ATIVADO: Menu de acessibilidade",
            ativou.first { it.tipo == TipoMudanca.SERVICO_ATIVADO }.descrever())

        val desativou = Comparador.diferencas(com, sem)
        assertTrue(desativou.any { it.tipo == TipoMudanca.SERVICO_DESATIVADO && it.servico == menu })
    }

    @Test
    fun mesmoServicoEmFormasDiferentesNaoEhMudanca() {
        val curto = menu.copy(componente = "com.android.systemui.accessibility.accessibilitymenu/.AccessibilityMenuService")
        val m = Comparador.diferencas(
            estado(servicos = Leitura.Ok(listOf(menu))),
            estado(servicos = Leitura.Ok(listOf(curto))),
        )
        assertTrue(m.isEmpty())
    }

    @Test
    fun leituraComFalhaNaoGeraMudanca() {
        val m = Comparador.diferencas(estado(wifi = Leitura.Ok(false)), estado(wifi = Leitura.Falha("bloqueada")))
        assertTrue(m.isEmpty())
    }

    @Test
    fun usaAccessibilityManagerQuandoSettingsFalha() {
        val m = Comparador.diferencas(
            estado(servicos = Leitura.Falha("x"), servicosManager = Leitura.Ok(emptyList())),
            estado(servicos = Leitura.Falha("x"), servicosManager = Leitura.Ok(listOf(menu))),
        )
        assertTrue(m.any { it.tipo == TipoMudanca.SERVICO_ATIVADO })
    }
}
