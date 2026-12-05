package io.github.nlobato.sentinela.monitor

import android.content.ContentResolver
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * Avisa na hora quando uma das configurações observadas muda.
 * Na PoC só funciona com o app aberto; serve para testar se o sistema
 * entrega essas notificações (inclusive para a chave oculta da depuração sem fio).
 */
class ObservadorDeConfiguracoes(
    private val resolver: ContentResolver,
    private val aoMudar: (nomeAmigavel: String) -> Unit,
) {

    private val alvos: Map<Uri, String> = mapOf(
        Settings.Global.getUriFor(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED) to "Opções do desenvolvedor",
        Settings.Global.getUriFor(Settings.Global.ADB_ENABLED) to "Depuração USB",
        Settings.Global.getUriFor(LeitorDeEstado.CHAVE_ADB_WIFI) to "Depuração sem fio",
        Settings.Secure.getUriFor(Settings.Secure.ACCESSIBILITY_ENABLED) to "Acessibilidade (geral)",
        Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) to "Serviços de Acessibilidade",
    )

    private val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            aoMudar(uri?.let { alvos[it] } ?: "Configuração desconhecida ($uri)")
        }
    }

    /** Devolve a lista de alvos que não puderam ser observados, com o motivo. */
    fun iniciar(): List<String> {
        val falhas = mutableListOf<String>()
        alvos.forEach { (uri, nome) ->
            try {
                resolver.registerContentObserver(uri, false, observador)
            } catch (e: Exception) {
                falhas += "$nome: ${e.javaClass.simpleName}: ${e.message}"
            }
        }
        return falhas
    }

    fun parar() {
        resolver.unregisterContentObserver(observador)
    }
}
