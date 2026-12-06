package io.github.nlobato.sentinela.vigia

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import io.github.nlobato.sentinela.monitor.TipoMudanca

/** Botão "Eu uso isso de propósito" dos alertas silenciáveis. Não é exportado. */
class SilenciarReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Alertas.ACAO_SILENCIAR) return
        val tipo = TipoMudanca.entries.firstOrNull { it.name == intent.getStringExtra(Alertas.EXTRA_TIPO) } ?: return
        // Só os tipos que a política permite silenciar.
        if (tipo != TipoMudanca.OPCOES_DESENVOLVEDOR && tipo != TipoMudanca.DEPURACAO_USB) return
        PreferenciasAlertas(context).silenciar(tipo)
        val id = intent.getIntExtra(Alertas.EXTRA_ID, -1)
        if (id >= 0) NotificationManagerCompat.from(context).cancel(id)
    }
}
