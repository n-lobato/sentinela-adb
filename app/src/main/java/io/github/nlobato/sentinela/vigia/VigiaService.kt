package io.github.nlobato.sentinela.vigia

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.nlobato.sentinela.MainActivity
import io.github.nlobato.sentinela.R
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.ObservadorDeConfiguracoes
import io.github.nlobato.sentinela.monitor.Vigilancia

/**
 * E1-06: serviço em primeiro plano que mantém o observador vivo com o app fora da tela.
 *
 * Sem ele, o Android congela o app em segundo plano e os avisos só são processados
 * quando o usuário volta (visto no G7 Power com a v0.4.0-dev: "percebido ao voltar").
 *
 * Tipo specialUse: monitoramento de segurança local não se encaixa nos outros tipos.
 * Pode ser iniciado no boot (o Android 15 restringe só dataSync, camera, mediaPlayback,
 * phoneCall, mediaProjection e microphone).
 */
class VigiaService : Service() {

    private var observador: ObservadorDeConfiguracoes? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        criarCanal(this)

        val abrirApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notificacao = NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle("SentinelaADB está vigiando")
            .setContentText("Você será avisado se a depuração ou a Acessibilidade mudarem.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(abrirApp)
            .build()

        ServiceCompat.startForeground(
            this,
            ID_NOTIFICACAO,
            notificacao,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            },
        )

        val leitor = LeitorDeEstado(applicationContext)
        Vigilancia.atualizar(leitor)
        observador = ObservadorDeConfiguracoes(contentResolver) { Vigilancia.atualizar(leitor) }
            .also { it.iniciar() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        observador?.parar()
        observador = null
        super.onDestroy()
    }

    companion object {
        const val CANAL = "vigia"
        private const val ID_NOTIFICACAO = 1

        fun iniciar(contexto: Context) {
            ContextCompat.startForegroundService(contexto, Intent(contexto, VigiaService::class.java))
        }

        fun parar(contexto: Context) {
            contexto.stopService(Intent(contexto, VigiaService::class.java))
        }

        private fun criarCanal(contexto: Context) {
            val canal = NotificationChannel(CANAL, "Vigia em segundo plano", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Aviso fixo de que o SentinelaADB está vigiando"
                setShowBadge(false)
            }
            contexto.getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
        }
    }
}
