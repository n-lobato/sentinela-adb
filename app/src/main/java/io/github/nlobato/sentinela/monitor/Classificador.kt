package io.github.nlobato.sentinela.monitor

/** Resultado da comparação dos serviços ativos com a lista permitida. */
data class Classificacao(
    val permitidos: List<ServicoAcessibilidade>,
    /** Serviços ativos fora da lista permitida: são o motivo de alerta. */
    val novos: List<ServicoAcessibilidade>,
)

/** Proposta da configuração inicial (decisão de 06/12/2026, ver docs/PLANO-ETAPA-1.md). */
data class PropostaInicial(
    /** Serviços de sistema: entram aceitos. */
    val aceitosAutomaticamente: List<ServicoAcessibilidade>,
    /** Serviços instalados pelo usuário, ou de origem desconhecida: precisam de confirmação um por um. */
    val paraConfirmar: List<ServicoAcessibilidade>,
)

/** Regras puras (sem Android), testadas em ClassificadorTest. */
object Classificador {

    fun classificar(ativos: List<ServicoAcessibilidade>, permitidos: Set<String>): Classificacao {
        val (ok, novos) = ativos.partition { servico ->
            permitidos.any { Componente.mesmoServico(it, servico.componente) }
        }
        return Classificacao(permitidos = ok, novos = novos)
    }

    /**
     * Origem desconhecida (sistema == null) vai para confirmação: na dúvida, o app não aceita sozinho.
     */
    fun propostaInicial(ativos: List<ServicoAcessibilidade>): PropostaInicial {
        val (sistema, outros) = ativos.partition { it.sistema == true }
        return PropostaInicial(aceitosAutomaticamente = sistema, paraConfirmar = outros)
    }
}
