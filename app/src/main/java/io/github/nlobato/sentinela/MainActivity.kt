package io.github.nlobato.sentinela

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.nlobato.sentinela.monitor.Classificador
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.Leitura
import io.github.nlobato.sentinela.monitor.ListaPermitida
import io.github.nlobato.sentinela.monitor.ObservadorDeConfiguracoes
import io.github.nlobato.sentinela.monitor.Relatorio
import io.github.nlobato.sentinela.monitor.Vigilancia
import io.github.nlobato.sentinela.ui.TelaProvaDeConceito
import io.github.nlobato.sentinela.vigia.PreferenciasAlertas
import io.github.nlobato.sentinela.vigia.PreferenciasVigia
import io.github.nlobato.sentinela.vigia.Verificacao
import io.github.nlobato.sentinela.vigia.VigiaService

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val leitor = LeitorDeEstado(applicationContext)
        val lista = ListaPermitida(applicationContext)
        val prefsVigia = PreferenciasVigia(applicationContext)
        val prefsAlertas = PreferenciasAlertas(applicationContext)

        // Linha de base compartilhada com o serviço de vigia (E1-06).
        Verificacao.executar(applicationContext, leitor)
        // Se a vigia estava ligada e o serviço morreu, religa ao abrir o app.
        if (prefsVigia.ligada()) iniciarVigia()

        setContent {
            MaterialTheme {
                val estado = Vigilancia.estado.collectAsState().value ?: leitor.ler()
                val registro by Vigilancia.registro.collectAsState()
                var falhasObservador by remember { mutableStateOf(emptyList<String>()) }
                var listaConfigurada by remember { mutableStateOf(lista.configurada()) }
                var permitidos by remember { mutableStateOf(lista.componentes()) }
                var vigiaLigada by remember { mutableStateOf(prefsVigia.ligada()) }
                var silenciados by remember { mutableStateOf(prefsAlertas.silenciados()) }

                val pedirNotificacao = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { concedida ->
                    if (!concedida) {
                        Toast.makeText(
                            this,
                            "Sem permissão de notificação, a vigia funciona, mas os alertas não aparecem.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    prefsVigia.definir(true)
                    iniciarVigia()
                    vigiaLigada = true
                }

                // Fonte principal: Settings.Secure; se falhar, o AccessibilityManager.
                val ativos = (estado.servicosPorSettings as? Leitura.Ok)?.valor
                    ?: (estado.servicosPorManager as? Leitura.Ok)?.valor
                    ?: emptyList()
                val classificacao = Classificador.classificar(ativos, permitidos)

                // Observa as configurações enquanto a tela existe (útil com a vigia desligada).
                DisposableEffect(Unit) {
                    val observador = ObservadorDeConfiguracoes(contentResolver) { Verificacao.executar(applicationContext, leitor) }
                    falhasObservador = observador.iniciar()
                    onDispose { observador.parar() }
                }

                // Relê ao voltar: se algo só for percebido aqui, a vigia não estava funcionando.
                LifecycleResumeEffect(Unit) {
                    Verificacao.executar(applicationContext, leitor, " (percebido ao voltar)")
                    silenciados = prefsAlertas.silenciados()
                    onPauseOrDispose { }
                }

                Scaffold { preenchimento ->
                    TelaProvaDeConceito(
                        estado = estado,
                        registro = registro,
                        falhasObservador = falhasObservador,
                        preenchimento = preenchimento,
                        aoAtualizar = { Verificacao.executar(applicationContext, leitor) },
                        aoCopiarRelatorio = {
                            copiar(
                                Relatorio.texto(
                                    estado, registro, falhasObservador, versaoDoApp(),
                                    listaConfigurada = listaConfigurada,
                                    classificacao = classificacao,
                                    vigiaLigada = vigiaLigada,
                                    silenciados = silenciados.map { it.name },
                                ),
                            )
                        },
                        aoAbrirDesenvolvedor = { abrir(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) },
                        aoAbrirAcessibilidade = { abrir(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                        listaConfigurada = listaConfigurada,
                        proposta = Classificador.propostaInicial(ativos),
                        classificacao = classificacao,
                        aoConcluirConfiguracao = { aceitos ->
                            lista.concluirConfiguracao(aceitos)
                            permitidos = lista.componentes()
                            listaConfigurada = true
                        },
                        aoAceitar = { componente ->
                            lista.aceitar(componente)
                            permitidos = lista.componentes()
                        },
                        aoRemover = { componente ->
                            lista.remover(componente)
                            permitidos = lista.componentes()
                        },
                        aoRefazerConfiguracao = {
                            lista.limpar()
                            permitidos = emptySet()
                            listaConfigurada = false
                        },
                        vigiaLigada = vigiaLigada,
                        silenciados = silenciados.size,
                        aoReativarAlertas = {
                            prefsAlertas.reativarTodos()
                            silenciados = emptySet()
                        },
                        aoAlternarVigia = { ligar ->
                            if (ligar) {
                                val precisaPedir = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                                    PackageManager.PERMISSION_GRANTED
                                if (precisaPedir) {
                                    pedirNotificacao.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    prefsVigia.definir(true)
                                    iniciarVigia()
                                    vigiaLigada = true
                                }
                            } else {
                                prefsVigia.definir(false)
                                VigiaService.parar(this)
                                vigiaLigada = false
                            }
                        },
                    )
                }
            }
        }
    }

    private fun iniciarVigia() {
        try {
            VigiaService.iniciar(this)
        } catch (e: Exception) {
            Toast.makeText(this, "Não foi possível ligar a vigia: ${e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
        }
    }

    private fun versaoDoApp(): String = try {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0).versionName ?: "?"
    } catch (e: Exception) {
        "?"
    }

    private fun copiar(texto: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        if (clipboard == null) {
            Toast.makeText(this, "Não foi possível acessar a área de transferência", Toast.LENGTH_LONG).show()
            return
        }
        try {
            clipboard.setPrimaryClip(ClipData.newPlainText("Relatório SentinelaADB", texto))
        } catch (e: Exception) {
            Toast.makeText(this, "Falha ao copiar o relatório: ${e.javaClass.simpleName}", Toast.LENGTH_LONG).show()
            return
        }
        // A partir do Android 13 o próprio sistema avisa que algo foi copiado.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, "Relatório copiado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun abrir(acao: String) {
        try {
            startActivity(Intent(acao))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Esta tela não existe neste aparelho", Toast.LENGTH_LONG).show()
        }
    }
}
