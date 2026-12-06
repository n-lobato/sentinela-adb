package io.github.nlobato.sentinela.vigia

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Religa a vigia quando o celular liga ou quando o app é atualizado,
 * se o usuário tiver deixado a vigia ligada.
 */
class InicioReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val acao = intent.action
        if (acao != Intent.ACTION_BOOT_COMPLETED && acao != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (!PreferenciasVigia(context).ligada()) return
        try {
            VigiaService.iniciar(context)
        } catch (e: Exception) {
            // Sem rede de segurança ainda; o E1-09 (verificação periódica) cobre este caso.
            Log.w("SentinelaADB", "Não foi possível religar a vigia após $acao", e)
        }
    }
}
