package io.github.nlobato.sentinela

import android.app.UiAutomation
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.nlobato.sentinela.monitor.Componente
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.Leitura
import io.github.nlobato.sentinela.monitor.ObservadorDeConfiguracoes
import io.github.nlobato.sentinela.monitor.Relatorio
import io.github.nlobato.sentinela.monitor.ServicoAcessibilidade
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Testes da prova de conceito em emulador.
 *
 * O shell do teste tem poderes de ADB, como o malware depois do pareamento.
 * O app (LeitorDeEstado) roda com as permissões de um app comum.
 * Cada teste compara o que o shell sabe com o que o app conseguiu ler.
 *
 * As linhas com a etiqueta "SentinelaPoC" no logcat formam o relatório.
 */
@RunWith(AndroidJUnit4::class)
class ProvaDeConceitoTest {

    private val instrumentacao = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacao.targetContext
    private val leitor = LeitorDeEstado(contexto)

    /**
     * E1-03: por padrão o UiAutomation suprime os outros serviços de Acessibilidade enquanto está
     * conectado. Era por isso que o serviço falso nunca aparecia no AccessibilityManager do emulador.
     */
    private val automacao: UiAutomation by lazy {
        instrumentacao.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    }

    private fun shell(comando: String): String {
        val pfd = automacao.executeShellCommand(comando)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }.trim()
    }

    private fun registrar(mensagem: String) {
        Log.i(ETIQUETA, mensagem)
    }

    private fun esperado(valorShell: String): Leitura<Boolean>? =
        valorShell.toIntOrNull()?.let { Leitura.Ok(it != 0) }

    private fun restaurar(tabela: String, chave: String, original: String) {
        if (original == "null" || original.isEmpty()) shell("settings delete $tabela $chave")
        else shell("settings put $tabela $chave $original")
    }

    @Test
    fun f01_opcoesDoDesenvolvedor() {
        val chave = "development_settings_enabled"
        val original = shell("settings get global $chave")
        try {
            for (valor in listOf("1", "0")) {
                shell("settings put global $chave $valor")
                val lido = leitor.ler().opcoesDesenvolvedor
                registrar("F01 shell=$valor app=${Relatorio.descrever(lido)}")
                assertEquals(esperado(valor), lido)
            }
        } finally {
            restaurar("global", chave, original)
        }
    }

    @Test
    fun f02_depuracaoUsb() {
        // Só leitura: desligar o ADB derrubaria a conexão com o emulador.
        val valor = shell("settings get global adb_enabled")
        val lido = leitor.ler().depuracaoUsb
        registrar("F02 shell=$valor app=${Relatorio.descrever(lido)}")
        assertEquals(esperado(valor), lido)
    }

    @Test
    fun f03_depuracaoSemFio() {
        val chave = LeitorDeEstado.CHAVE_ADB_WIFI
        val original = shell("settings get global $chave")
        try {
            for (valor in listOf("1", "0")) {
                shell("settings put global $chave $valor")
                Thread.sleep(500)
                // O sistema pode desfazer sozinho (ex.: sem Wi-Fi), por isso o valor de referência é relido.
                val real = shell("settings get global $chave")
                val lido = leitor.ler().depuracaoSemFio
                registrar("F03 pedido=$valor shell=$real app=${Relatorio.descrever(lido)}")
                // Bloqueio da leitura é um resultado válido da PoC; só falha se o app ler um valor errado.
                if (lido is Leitura.Ok) assertEquals(esperado(real), lido)
            }
        } finally {
            restaurar("global", chave, original)
        }
    }

    @Test
    fun f04_servicoDeAcessibilidade() {
        val componente = "${instrumentacao.context.packageName}/${ServicoFalso::class.java.name}"
        val originalServicos = shell("settings get secure enabled_accessibility_services")
        val originalLigada = shell("settings get secure accessibility_enabled")
        try {
            shell("settings put secure enabled_accessibility_services $componente")
            shell("settings put secure accessibility_enabled 1")

            val porSettings = leitor.ler().servicosPorSettings
            registrar("F04 settings=${descreverLista(porSettings)}")
            assertTrue(
                "Settings.Secure não mostrou o serviço falso",
                porSettings is Leitura.Ok && porSettings.valor.any { it.componente == componente },
            )

            // E1-02: o nome exibido é o do serviço (android:label no manifesto de teste).
            val falso = (porSettings as Leitura.Ok).valor.first { it.componente == componente }
            registrar("F04 rotulo=${falso.rotulo}")
            assertEquals("Serviço falso de teste", falso.rotulo)

            // O AccessibilityManager atualiza de forma assíncrona.
            fun contem(leitura: Leitura<List<ServicoAcessibilidade>>) =
                leitura is Leitura.Ok && leitura.valor.any { Componente.mesmoServico(it.componente, componente) }

            var porManager = leitor.ler().servicosPorManager
            var tentativas = 0
            while (tentativas < 20 && !contem(porManager)) {
                Thread.sleep(500)
                porManager = leitor.ler().servicosPorManager
                tentativas++
            }
            registrar("F04 manager=${descreverLista(porManager)} (após ${tentativas * 500} ms)")
            assertTrue("AccessibilityManager não mostrou o serviço falso após ${tentativas * 500} ms", contem(porManager))

            // As duas vias precisam descrever o mesmo conjunto, já normalizado (E1-01).
            val conjuntoSettings = (leitor.ler().servicosPorSettings as Leitura.Ok).valor.map { it.componente }.toSet()
            val conjuntoManager = (porManager as Leitura.Ok).valor.map { it.componente }.toSet()
            registrar("F04 vias iguais=${conjuntoSettings == conjuntoManager}")
            assertEquals("As duas vias divergem", conjuntoSettings, conjuntoManager)
        } finally {
            restaurar("secure", "enabled_accessibility_services", originalServicos)
            restaurar("secure", "accessibility_enabled", originalLigada)
        }
    }

    @Test
    fun f05_observadorEmTempoReal() {
        val eventos = CopyOnWriteArrayList<String>()
        val observador = ObservadorDeConfiguracoes(contexto.contentResolver) { eventos.add(it) }
        val chaveDev = "development_settings_enabled"
        val chaveWifi = LeitorDeEstado.CHAVE_ADB_WIFI
        val originalDev = shell("settings get global $chaveDev")
        val originalWifi = shell("settings get global $chaveWifi")

        instrumentacao.runOnMainSync {
            val falhas = observador.iniciar()
            registrar("F05 falhas ao registrar=${if (falhas.isEmpty()) "nenhuma" else falhas.joinToString()}")
        }
        try {
            shell("settings put global $chaveDev ${if (originalDev == "1") "0" else "1"}")
            shell("settings put global $chaveWifi 1")
            Thread.sleep(3000)
            instrumentacao.waitForIdleSync()
            registrar("F05 eventos recebidos=${eventos.toList()}")
            assertTrue("Nenhum aviso de mudança nas opções do desenvolvedor", eventos.contains("Opções do desenvolvedor"))
            assertTrue("Nenhum aviso de mudança na depuração sem fio", eventos.contains("Depuração sem fio"))
        } finally {
            instrumentacao.runOnMainSync { observador.parar() }
            restaurar("global", chaveDev, originalDev)
            restaurar("global", chaveWifi, originalWifi)
        }
    }

    @Test
    fun f06_relatorio() {
        val texto = Relatorio.texto(leitor.ler(), emptyList(), emptyList(), "teste")
        texto.lines().forEach { registrar("F06 | $it") }
        assertTrue(texto.contains("Android"))
    }

    private fun descreverLista(leitura: Leitura<List<ServicoAcessibilidade>>): String =
        when (leitura) {
            is Leitura.Falha -> "falha (${leitura.motivo})"
            is Leitura.Ok -> if (leitura.valor.isEmpty()) "vazia" else leitura.valor.joinToString { Relatorio.descrever(it) }
        }

    companion object {
        const val ETIQUETA = "SentinelaPoC"
    }
}
