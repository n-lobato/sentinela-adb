package io.github.nlobato.sentinela

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.nlobato.sentinela.monitor.Classificador
import io.github.nlobato.sentinela.monitor.Comparador
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.Leitura
import io.github.nlobato.sentinela.monitor.ListaPermitida
import io.github.nlobato.sentinela.monitor.ObservadorDeConfiguracoes
import io.github.nlobato.sentinela.monitor.Relatorio
import io.github.nlobato.sentinela.ui.TelaProvaDeConceito

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val leitor = LeitorDeEstado(applicationContext)
        val lista = ListaPermitida(applicationContext)

        setContent {
            MaterialTheme {
                var estado by remember { mutableStateOf(leitor.ler()) }
                val registro = remember { mutableStateListOf<String>() }
                var falhasObservador by remember { mutableStateOf(emptyList<String>()) }
                var listaConfigurada by remember { mutableStateOf(lista.configurada()) }
                var permitidos by remember { mutableStateOf(lista.componentes()) }

                // Fonte principal: Settings.Secure; se falhar, o AccessibilityManager.
                val ativos = (estado.servicosPorSettings as? Leitura.Ok)?.valor
                    ?: (estado.servicosPorManager as? Leitura.Ok)?.valor
                    ?: emptyList()
                val classificacao = Classificador.classificar(ativos, permitidos)

                // Observa as configurações enquanto a tela existe.
                DisposableEffect(Unit) {
                    // E1-05: cada aviso relê o estado e só registra o que mudou de verdade.
                    val observador = ObservadorDeConfiguracoes(contentResolver) { _ ->
                        val novo = leitor.ler()
                        val mudancas = Comparador.diferencas(estado, novo)
                        estado = novo
                        val hora = Relatorio.hora(novo.momento)
                        mudancas.forEach { registro.add(0, "$hora  ${it.descrever()}") }
                    }
                    falhasObservador = observador.iniciar()
                    onDispose { observador.parar() }
                }

                // Relê ao voltar das Configurações, caso alguma notificação não tenha chegado.
                LifecycleResumeEffect(Unit) {
                    val novo = leitor.ler()
                    val mudancas = Comparador.diferencas(estado, novo)
                    estado = novo
                    val hora = Relatorio.hora(novo.momento)
                    mudancas.forEach { registro.add(0, "$hora  ${it.descrever()} (percebido ao voltar)") }
                    onPauseOrDispose { }
                }

                Scaffold { preenchimento ->
                    TelaProvaDeConceito(
                        estado = estado,
                        registro = registro,
                        falhasObservador = falhasObservador,
                        preenchimento = preenchimento,
                        aoAtualizar = { estado = leitor.ler() },
                        aoCopiarRelatorio = {
                            copiar(
                                Relatorio.texto(
                                    estado, registro, falhasObservador, versaoDoApp(),
                                    listaConfigurada = listaConfigurada,
                                    classificacao = classificacao,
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
                    )
                }
            }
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
