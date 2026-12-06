package io.github.nlobato.sentinela

import android.app.UiAutomation
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.nlobato.sentinela.monitor.Comparador
import io.github.nlobato.sentinela.monitor.Componente
import io.github.nlobato.sentinela.monitor.EstadoDispositivo
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.Mudanca
import io.github.nlobato.sentinela.monitor.ObservadorDeConfiguracoes
import io.github.nlobato.sentinela.monitor.TipoMudanca
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E1-05: avisos brutos do sistema x mudanças reais registradas.
 * Critério: uma ação gera um registro, mesmo que o sistema avise mais de uma vez.
 */
@RunWith(AndroidJUnit4::class)
class MudancasReaisTest {

    private val instrumentacao = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacao.targetContext
    private val leitor = LeitorDeEstado(contexto)

    private val automacao: UiAutomation by lazy {
        instrumentacao.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    }

    private fun shell(comando: String): String {
        val pfd = automacao.executeShellCommand(comando)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }.trim()
    }

    private fun restaurar(tabela: String, chave: String, original: String) {
        if (original == "null" || original.isEmpty()) shell("settings delete $tabela $chave")
        else shell("settings put $tabela $chave $original")
    }

    /** Executa a ação com o observador ligado e devolve (avisos brutos, mudanças reais). */
    private fun observar(acao: () -> Unit): Pair<Int, List<Mudanca>> {
        val avisos = AtomicInteger(0)
        val mudancas = CopyOnWriteArrayList<Mudanca>()
        val ultimo = AtomicReference<EstadoDispositivo>(leitor.ler())
        val observador = ObservadorDeConfiguracoes(contexto.contentResolver) {
            avisos.incrementAndGet()
            val novo = leitor.ler()
            mudancas += Comparador.diferencas(ultimo.get(), novo)
            ultimo.set(novo)
        }
        instrumentacao.runOnMainSync { observador.iniciar() }
        try {
            acao()
            Thread.sleep(3000)
            instrumentacao.waitForIdleSync()
        } finally {
            instrumentacao.runOnMainSync { observador.parar() }
        }
        return avisos.get() to mudancas.toList()
    }

    @Test
    fun ligarOpcoesDoDesenvolvedorGeraUmRegistro() {
        val chave = "development_settings_enabled"
        val original = shell("settings get global $chave")
        val novoValor = if (original == "1") "0" else "1"
        try {
            val (avisos, mudancas) = observar { shell("settings put global $chave $novoValor") }
            Log.i(ETIQUETA, "E1-05 dev avisos=$avisos mudancas=${mudancas.map { it.descrever() }}")
            assertEquals(1, mudancas.count { it.tipo == TipoMudanca.OPCOES_DESENVOLVEDOR })
        } finally {
            restaurar("global", chave, original)
        }
    }

    @Test
    fun ativarServicoGeraUmRegistroDoServico() {
        val componente = "${instrumentacao.context.packageName}/${ServicoFalso::class.java.name}"
        val originalServicos = shell("settings get secure enabled_accessibility_services")
        val originalLigada = shell("settings get secure accessibility_enabled")
        shell("settings delete secure enabled_accessibility_services")
        try {
            val (avisos, mudancas) = observar {
                shell("settings put secure enabled_accessibility_services $componente")
                shell("settings put secure accessibility_enabled 1")
            }
            Log.i(ETIQUETA, "E1-05 servico avisos=$avisos mudancas=${mudancas.map { it.descrever() }}")
            assertEquals(
                1,
                mudancas.count {
                    it.tipo == TipoMudanca.SERVICO_ATIVADO &&
                        it.servico != null && Componente.mesmoServico(it.servico!!.componente, componente)
                },
            )
            assertEquals(0, mudancas.count { it.tipo == TipoMudanca.SERVICO_DESATIVADO })
        } finally {
            restaurar("secure", "enabled_accessibility_services", originalServicos)
            restaurar("secure", "accessibility_enabled", originalLigada)
        }
    }

    companion object {
        const val ETIQUETA = "SentinelaPoC"
    }
}
