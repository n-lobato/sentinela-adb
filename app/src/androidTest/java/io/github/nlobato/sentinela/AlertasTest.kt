package io.github.nlobato.sentinela

import android.app.Notification
import android.app.NotificationManager
import android.app.UiAutomation
import android.os.Build
import android.os.ParcelFileDescriptor
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.nlobato.sentinela.monitor.ListaPermitida
import io.github.nlobato.sentinela.monitor.TipoMudanca
import io.github.nlobato.sentinela.vigia.Alertas
import io.github.nlobato.sentinela.vigia.PreferenciasAlertas
import io.github.nlobato.sentinela.vigia.VigiaService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E1-07: com a vigia rodando e a tela fechada, o "ataque" gera as notificações certas.
 */
@RunWith(AndroidJUnit4::class)
class AlertasTest {

    private val instrumentacao = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacao.targetContext
    private val nm = contexto.getSystemService(NotificationManager::class.java)
    private val componenteFalso = "${instrumentacao.context.packageName}/${ServicoFalso::class.java.name}"

    private val automacao: UiAutomation by lazy {
        instrumentacao.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    }

    private val originais = mutableMapOf<String, String>()

    private fun shell(comando: String): String {
        val pfd = automacao.executeShellCommand(comando)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }.trim()
    }

    private fun guardar(tabela: String, chave: String) {
        originais["$tabela $chave"] = shell("settings get $tabela $chave")
    }

    private fun alertasAtivos(): List<StatusBarNotification> =
        nm.activeNotifications.filter { it.notification.channelId != VigiaService.CANAL }

    private fun texto(n: StatusBarNotification): String {
        val extras = n.notification.extras
        return "${extras.getCharSequence(Notification.EXTRA_TITLE)} | ${extras.getCharSequence(Notification.EXTRA_BIG_TEXT)}"
    }

    @Before
    fun preparar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shell("pm grant ${contexto.packageName} android.permission.POST_NOTIFICATIONS")
        }
        guardar("global", "development_settings_enabled")
        guardar("secure", "enabled_accessibility_services")
        guardar("secure", "accessibility_enabled")
        shell("settings put global development_settings_enabled 0")
        shell("settings delete secure enabled_accessibility_services")

        ListaPermitida(contexto).concluirConfiguracao(emptyList())
        PreferenciasAlertas(contexto).reativarTodos()
        nm.cancelAll()

        ActivityScenario.launch(MainActivity::class.java).use {
            VigiaService.iniciar(contexto)
            Thread.sleep(2000)
        }
        Thread.sleep(1000)
        nm.cancelAll()
    }

    @After
    fun limpar() {
        VigiaService.parar(contexto)
        originais.forEach { (chaveCompleta, valor) ->
            if (valor == "null" || valor.isEmpty()) shell("settings delete $chaveCompleta")
            else shell("settings put $chaveCompleta $valor")
        }
        ListaPermitida(contexto).limpar()
        PreferenciasAlertas(contexto).reativarTodos()
        nm.cancelAll()
    }

    @Test
    fun servicoForaDaListaGeraAlertaAlto() {
        shell("settings put secure enabled_accessibility_services $componenteFalso")
        shell("settings put secure accessibility_enabled 1")
        Thread.sleep(3000)

        val alertas = alertasAtivos()
        Log.i(ETIQUETA, "E1-07 servico alertas=${alertas.map { "${it.notification.channelId}: ${texto(it)}" }}")
        val alerta = alertas.firstOrNull { texto(it).contains("Serviço falso de teste") }
        assertNotNull("Nenhum alerta do serviço falso", alerta)
        assertEquals(Alertas.CANAL_ALTO, alerta!!.notification.channelId)
        // Alerta alto não tem botão de silenciar.
        assertEquals(0, alerta.notification.actions?.size ?: 0)
    }

    @Test
    fun opcoesDoDesenvolvedorGeramAlertaNormalSilenciavel() {
        shell("settings put global development_settings_enabled 1")
        Thread.sleep(3000)

        val alerta = alertasAtivos().firstOrNull { texto(it).contains("Opções do desenvolvedor") }
        Log.i(ETIQUETA, "E1-07 dev alerta=${alerta?.let { texto(it) }}")
        assertNotNull("Nenhum alerta das opções do desenvolvedor", alerta)
        assertEquals(Alertas.CANAL_NORMAL, alerta!!.notification.channelId)
        assertEquals("Eu uso isso de propósito", alerta.notification.actions?.single()?.title?.toString())
    }

    @Test
    fun itemSilenciadoNaoGeraAlerta() {
        PreferenciasAlertas(contexto).silenciar(TipoMudanca.OPCOES_DESENVOLVEDOR)
        shell("settings put global development_settings_enabled 1")
        Thread.sleep(3000)

        val alerta = alertasAtivos().firstOrNull { texto(it).contains("Opções do desenvolvedor") }
        Log.i(ETIQUETA, "E1-07 silenciado alerta=${alerta?.let { texto(it) }}")
        assertNull("Alerta apareceu mesmo silenciado", alerta)
    }

    @Test
    fun desligarNaoGeraAlerta() {
        shell("settings put global development_settings_enabled 1")
        Thread.sleep(2000)
        nm.cancelAll()
        shell("settings put global development_settings_enabled 0")
        Thread.sleep(3000)
        assertEquals(0, alertasAtivos().size)
    }

    companion object {
        const val ETIQUETA = "SentinelaPoC"
    }
}
