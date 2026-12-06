package io.github.nlobato.sentinela.vigia

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.nlobato.sentinela.R
import io.github.nlobato.sentinela.monitor.Alerta
import io.github.nlobato.sentinela.monitor.Destino
import io.github.nlobato.sentinela.monitor.Prioridade

/** E1-07: mostra os alertas decididos pela PoliticaDeAlertas. */
object Alertas {

    const val CANAL_ALTO = "alertas_altos"
    const val CANAL_NORMAL = "alertas"
    const val ACAO_SILENCIAR = "io.github.nlobato.sentinela.SILENCIAR"
    const val EXTRA_TIPO = "tipo"
    const val EXTRA_ID = "id"

    fun criarCanais(contexto: Context) {
        val nm = contexto.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CANAL_ALTO, "Alertas importantes", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Depuração por Wi-Fi ligada ou app novo com controle da tela"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CANAL_NORMAL, "Alertas", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Opções do desenvolvedor ou depuração USB ligadas"
            },
        )
    }

    fun notificar(contexto: Context, alertas: List<Alerta>) {
        if (alertas.isEmpty()) return
        criarCanais(contexto)
        val nm = NotificationManagerCompat.from(contexto)
        if (!nm.areNotificationsEnabled()) {
            Log.w("SentinelaADB", "Notificações desligadas: ${alertas.size} alerta(s) não mostrado(s)")
            return
        }
        alertas.forEach { alerta ->
            val id = idPara(alerta.chave)
            val acaoConfiguracoes = when (alerta.destino) {
                Destino.DESENVOLVEDOR -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
                Destino.ACESSIBILIDADE -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            }
            val abrirConfiguracoes = PendingIntent.getActivity(
                contexto,
                id,
                Intent(acaoConfiguracoes).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val alta = alerta.prioridade == Prioridade.ALTA
            val construtor = NotificationCompat.Builder(contexto, if (alta) CANAL_ALTO else CANAL_NORMAL)
                .setSmallIcon(R.drawable.ic_notificacao)
                .setContentTitle(alerta.titulo)
                .setContentText(alerta.texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alerta.texto))
                .setPriority(if (alta) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(abrirConfiguracoes)

            alerta.silenciavel?.let { tipo ->
                val silenciar = PendingIntent.getBroadcast(
                    contexto,
                    id,
                    Intent(contexto, SilenciarReceiver::class.java)
                        .setAction(ACAO_SILENCIAR)
                        .putExtra(EXTRA_TIPO, tipo.name)
                        .putExtra(EXTRA_ID, id),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                construtor.addAction(0, "Eu uso isso de propósito", silenciar)
            }

            try {
                nm.notify(id, construtor.build())
            } catch (e: SecurityException) {
                Log.w("SentinelaADB", "Sem permissão para notificar", e)
            }
        }
    }

    /** Mesmo alerta, mesmo id: o novo substitui o anterior em vez de empilhar. */
    fun idPara(chave: String): Int = 1000 + (chave.hashCode() and 0x0FFFFFFF) % 100_000
}
