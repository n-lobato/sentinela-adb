package io.github.nlobato.sentinela.monitor

import android.os.Build
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Relatorio {

    private val formato = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("pt", "BR"))

    fun hora(momento: Long): String = formato.format(Date(momento))

    fun texto(
        estado: EstadoDispositivo,
        registro: List<String>,
        falhasObservador: List<String>,
        versaoApp: String,
        listaConfigurada: Boolean? = null,
        classificacao: Classificacao? = null,
        vigiaLigada: Boolean? = null,
        silenciados: List<String>? = null,
    ): String = buildString {
        appendLine("SentinelaADB $versaoApp: relatório")
        appendLine("Gerado em: ${hora(estado.momento)}")
        appendLine("Aparelho: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        if (vigiaLigada != null) appendLine("Vigia em segundo plano: ${if (vigiaLigada) "LIGADA" else "desligada"}")
        if (silenciados != null) appendLine("Alertas silenciados: ${if (silenciados.isEmpty()) "nenhum" else silenciados.joinToString()}")
        appendLine()
        appendLine("[Leituras]")
        appendLine("Opções do desenvolvedor: ${descrever(estado.opcoesDesenvolvedor)}")
        appendLine("Depuração USB: ${descrever(estado.depuracaoUsb)}")
        appendLine("Depuração sem fio: ${descrever(estado.depuracaoSemFio)}")
        appendLine("Acessibilidade (geral): ${descrever(estado.acessibilidadeLigada)}")
        appendLine()
        appendLine("[Serviços de Acessibilidade via Settings.Secure]")
        appendServicos(estado.servicosPorSettings)
        appendLine()
        appendLine("[Serviços de Acessibilidade via AccessibilityManager]")
        appendServicos(estado.servicosPorManager)
        appendLine()
        if (listaConfigurada != null) {
            appendLine("[Lista permitida]")
            if (!listaConfigurada) {
                appendLine("Ainda não configurada")
            } else if (classificacao != null) {
                appendLine("Permitidos ativos: ${classificacao.permitidos.size}")
                if (classificacao.novos.isEmpty()) appendLine("Fora da lista: nenhum")
                else classificacao.novos.forEach { appendLine("FORA DA LISTA: ${descrever(it)}") }
            }
            appendLine()
        }
        appendLine("[Observador em tempo real]")
        if (falhasObservador.isEmpty()) appendLine("Todos os alvos registrados")
        else falhasObservador.forEach { appendLine("Falhou: $it") }
        appendLine()
        appendLine("[Registro de mudanças]")
        if (registro.isEmpty()) appendLine("(nenhuma mudança registrada)")
        else registro.forEach { appendLine(it) }
    }

    fun descrever(leitura: Leitura<Boolean>): String = when (leitura) {
        is Leitura.Ok -> if (leitura.valor) "LIGADA" else "desligada"
        is Leitura.Falha -> "não foi possível ler (${leitura.motivo})"
    }

    fun descrever(servico: ServicoAcessibilidade): String {
        val nome = servico.rotulo ?: "app não visível"
        val tipo = when (servico.sistema) {
            true -> "sistema"
            false -> "instalado pelo usuário"
            null -> "origem desconhecida"
        }
        return "$nome ($tipo): ${servico.componente}"
    }

    private fun StringBuilder.appendServicos(leitura: Leitura<List<ServicoAcessibilidade>>) {
        when (leitura) {
            is Leitura.Falha -> appendLine("Não foi possível ler (${leitura.motivo})")
            is Leitura.Ok ->
                if (leitura.valor.isEmpty()) appendLine("(nenhum serviço ativo)")
                else leitura.valor.forEach { appendLine("- ${descrever(it)}") }
        }
    }
}
