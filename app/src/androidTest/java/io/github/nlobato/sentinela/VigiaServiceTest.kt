package io.github.nlobato.sentinela

import android.app.ActivityManager
import android.app.UiAutomation
import android.content.Context
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.nlobato.sentinela.monitor.Vigilancia
import io.github.nlobato.sentinela.vigia.VigiaService
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E1-06: com a tela fechada, o serviço registra a mudança sozinho, na hora.
 * O congelamento real de apps em segundo plano só é verificável no aparelho
 * (roteiro do E1-06); aqui se confere que o serviço roda em primeiro plano e observa.
 */
@RunWith(AndroidJUnit4::class)
class VigiaServiceTest {

    private val instrumentacao = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacao.targetContext

    private val automacao: UiAutomation by lazy {
        instrumentacao.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    }

    private fun shell(comando: String): String {
        val pfd = automacao.executeShellCommand(comando)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }.trim()
    }

    @Suppress("DEPRECATION")
    private fun servicoEmPrimeiroPlano(): Boolean {
        val am = contexto.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return am.getRunningServices(Int.MAX_VALUE).any {
            it.service.className == VigiaService::class.java.name && it.foreground
        }
    }

    @Test
    fun servicoRegistraMudancaComATelaFechada() {
        val chave = "development_settings_enabled"
        val original = shell("settings get global $chave")
        try {
            // Abrir a tela coloca o app em primeiro plano, condição para iniciar o serviço.
            ActivityScenario.launch(MainActivity::class.java).use {
                VigiaService.iniciar(contexto)
                Thread.sleep(2000)
            }
            // Tela fechada: o observador dela foi desligado; só o serviço observa.
            Thread.sleep(1000)
            assertTrue("O serviço não está em primeiro plano", servicoEmPrimeiroPlano())

            val antes = Vigilancia.registro.value.size
            shell("settings put global $chave ${if (original == "1") "0" else "1"}")
            Thread.sleep(3000)
            val novas = Vigilancia.registro.value.take(Vigilancia.registro.value.size - antes)
            Log.i(ETIQUETA, "E1-06 linhas novas=$novas")
            assertTrue(
                "O serviço não registrou a mudança",
                novas.any { it.contains("Opções do desenvolvedor") && !it.contains("percebido ao voltar") },
            )
        } finally {
            VigiaService.parar(contexto)
            if (original == "null" || original.isEmpty()) shell("settings delete global $chave")
            else shell("settings put global $chave $original")
        }
    }

    companion object {
        const val ETIQUETA = "SentinelaPoC"
    }
}
