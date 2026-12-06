package io.github.nlobato.sentinela.monitor

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/**
 * Lê o estado das configurações sensíveis sem nenhuma permissão especial.
 * Cada leitura é isolada: se uma falhar, as outras continuam.
 */
class LeitorDeEstado(private val context: Context) {

    private val resolver = context.contentResolver
    private val pm = context.packageManager

    fun ler(): EstadoDispositivo = EstadoDispositivo(
        momento = System.currentTimeMillis(),
        opcoesDesenvolvedor = lerGlobal(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, ausenteSignificaDesligada = true),
        depuracaoUsb = lerGlobal(Settings.Global.ADB_ENABLED),
        depuracaoSemFio = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            lerGlobal(CHAVE_ADB_WIFI, ausenteSignificaDesligada = true)
        } else {
            Leitura.Falha("A depuração sem fio só existe a partir do Android 11")
        },
        acessibilidadeLigada = lerSecure(Settings.Secure.ACCESSIBILITY_ENABLED, ausenteSignificaDesligada = true),
        servicosPorSettings = lerServicosPorSettings(),
        servicosPorManager = lerServicosPorManager(),
    )

    /**
     * Em aparelhos onde a opção nunca foi ligada, a chave simplesmente não existe.
     * Os testes em emulador (Android 11 a 15) mostraram isso para as opções do desenvolvedor,
     * e o mesmo pode acontecer com a Acessibilidade em aparelho que nunca a usou.
     */
    private fun lerGlobal(chave: String, ausenteSignificaDesligada: Boolean = false): Leitura<Boolean> =
        interpretar(chave, ausenteSignificaDesligada) { Settings.Global.getString(resolver, chave) }

    private fun lerSecure(chave: String, ausenteSignificaDesligada: Boolean = false): Leitura<Boolean> =
        interpretar(chave, ausenteSignificaDesligada) { Settings.Secure.getString(resolver, chave) }

    private fun interpretar(
        chave: String,
        ausenteSignificaDesligada: Boolean = false,
        leitura: () -> String?,
    ): Leitura<Boolean> = try {
        when (val bruto = leitura()) {
            null -> if (ausenteSignificaDesligada) Leitura.Ok(false) else Leitura.Falha("Chave '$chave' ausente (pode nunca ter sido ativada neste aparelho)")
            else -> bruto.trim().toIntOrNull()
                ?.let { Leitura.Ok(it != 0) }
                ?: Leitura.Falha("Valor inesperado em '$chave': \"$bruto\"")
        }
    } catch (e: SecurityException) {
        Leitura.Falha("Leitura bloqueada pelo Android: ${e.message}")
    } catch (e: Exception) {
        Leitura.Falha("Erro ao ler '$chave': ${e.javaClass.simpleName}: ${e.message}")
    }

    private fun lerServicosPorSettings(): Leitura<List<ServicoAcessibilidade>> = try {
        val bruto = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        val componentes = bruto.orEmpty().split(':').map { it.trim() }.filter { it.isNotEmpty() }
        Leitura.Ok(componentes.map(::descrever))
    } catch (e: SecurityException) {
        Leitura.Falha("Leitura bloqueada pelo Android: ${e.message}")
    } catch (e: Exception) {
        Leitura.Falha("Erro: ${e.javaClass.simpleName}: ${e.message}")
    }

    private fun lerServicosPorManager(): Leitura<List<ServicoAcessibilidade>> = try {
        val am = context.getSystemService(AccessibilityManager::class.java)
            ?: return Leitura.Falha("AccessibilityManager indisponível")
        val lista = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        Leitura.Ok(lista.map { descrever(it.id) })
    } catch (e: SecurityException) {
        Leitura.Falha("Leitura bloqueada pelo Android: ${e.message}")
    } catch (e: Exception) {
        Leitura.Falha("Erro: ${e.javaClass.simpleName}: ${e.message}")
    }

    private fun descrever(bruto: String): ServicoAcessibilidade {
        // Forma completa, para as duas vias do sistema descreverem o mesmo serviço do mesmo jeito.
        val componente = Componente.normalizar(bruto) ?: bruto
        val pacote = Componente.pacote(bruto) ?: bruto.substringBefore('/')
        val info: ApplicationInfo? = try {
            @Suppress("DEPRECATION")
            pm.getApplicationInfo(pacote, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        return ServicoAcessibilidade(
            componente = componente,
            pacote = pacote,
            // Nome do serviço como aparece nas Configurações; se não houver, o nome do app.
            rotulo = rotuloDoServico(componente) ?: info?.loadLabel(pm)?.toString(),
            sistema = info?.let { (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0 },
        )
    }

    /**
     * No G7 Power (etapa 0) o relatório mostrava "com.android.systemui.accessibility..."
     * em vez de "Menu de acessibilidade", porque usava o nome do app.
     * Quando o serviço não tem nome próprio, o Android devolve o nome do pacote; nesse caso
     * o resultado é descartado para cair no nome do app.
     */
    private fun rotuloDoServico(componente: String): String? {
        val nome = ComponentName.unflattenFromString(componente) ?: return null
        return try {
            @Suppress("DEPRECATION")
            pm.getServiceInfo(nome, 0).loadLabel(pm).toString()
                .takeIf { it.isNotBlank() && it != nome.packageName && it != nome.className }
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }

    companion object {
        /**
         * Chave oculta (não faz parte da API pública) usada pela Depuração sem fio.
         * Descobrir se um app comum consegue lê-la é uma das perguntas desta PoC.
         */
        const val CHAVE_ADB_WIFI = "adb_wifi_enabled"
    }
}
