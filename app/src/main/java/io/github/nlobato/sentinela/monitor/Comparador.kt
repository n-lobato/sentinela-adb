package io.github.nlobato.sentinela.monitor

enum class TipoMudanca {
    OPCOES_DESENVOLVEDOR,
    DEPURACAO_USB,
    DEPURACAO_WIFI,
    ACESSIBILIDADE_GERAL,
    SERVICO_ATIVADO,
    SERVICO_DESATIVADO,
}

/** Uma mudança real de estado, já sem duplicatas. */
data class Mudanca(
    val tipo: TipoMudanca,
    val ligado: Boolean,
    val servico: ServicoAcessibilidade? = null,
) {
    fun descrever(): String {
        val estado = if (ligado) "LIGADA" else "desligada"
        val nome = servico?.let { it.rotulo ?: it.pacote }
        return when (tipo) {
            TipoMudanca.OPCOES_DESENVOLVEDOR -> "Opções do desenvolvedor: $estado"
            TipoMudanca.DEPURACAO_USB -> "Depuração USB: $estado"
            TipoMudanca.DEPURACAO_WIFI -> "Depuração por Wi-Fi: $estado"
            TipoMudanca.ACESSIBILIDADE_GERAL -> "Acessibilidade (geral): $estado"
            TipoMudanca.SERVICO_ATIVADO -> "Serviço de Acessibilidade ATIVADO: $nome"
            TipoMudanca.SERVICO_DESATIVADO -> "Serviço de Acessibilidade desativado: $nome"
        }
    }
}

/**
 * E1-05. O Android avisa a mesma mudança duas ou mais vezes (visto no G7 Power).
 * Em vez de agrupar avisos por tempo, o que deixaria escapar um liga-desliga rápido,
 * cada aviso relê o estado e só conta o que mudou desde a última leitura.
 * O aviso duplicado encontra o mesmo estado e não gera nada.
 *
 * Leituras com falha são ignoradas: não dá para afirmar que algo mudou.
 */
object Comparador {

    fun diferencas(anterior: EstadoDispositivo, atual: EstadoDispositivo): List<Mudanca> {
        val mudancas = mutableListOf<Mudanca>()

        fun comparar(tipo: TipoMudanca, antes: Leitura<Boolean>, depois: Leitura<Boolean>) {
            if (antes is Leitura.Ok && depois is Leitura.Ok && antes.valor != depois.valor) {
                mudancas += Mudanca(tipo, depois.valor)
            }
        }

        comparar(TipoMudanca.OPCOES_DESENVOLVEDOR, anterior.opcoesDesenvolvedor, atual.opcoesDesenvolvedor)
        comparar(TipoMudanca.DEPURACAO_USB, anterior.depuracaoUsb, atual.depuracaoUsb)
        comparar(TipoMudanca.DEPURACAO_WIFI, anterior.depuracaoSemFio, atual.depuracaoSemFio)
        comparar(TipoMudanca.ACESSIBILIDADE_GERAL, anterior.acessibilidadeLigada, atual.acessibilidadeLigada)

        val antes = servicos(anterior)
        val depois = servicos(atual)
        if (antes != null && depois != null) {
            depois.filter { d -> antes.none { Componente.mesmoServico(it.componente, d.componente) } }
                .forEach { mudancas += Mudanca(TipoMudanca.SERVICO_ATIVADO, true, it) }
            antes.filter { a -> depois.none { Componente.mesmoServico(it.componente, a.componente) } }
                .forEach { mudancas += Mudanca(TipoMudanca.SERVICO_DESATIVADO, false, it) }
        }
        return mudancas
    }

    /** Mesma prioridade do resto do app: Settings.Secure, depois AccessibilityManager. */
    private fun servicos(estado: EstadoDispositivo): List<ServicoAcessibilidade>? =
        (estado.servicosPorSettings as? Leitura.Ok)?.valor
            ?: (estado.servicosPorManager as? Leitura.Ok)?.valor
}
