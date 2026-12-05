package io.github.nlobato.sentinela.monitor

/**
 * Resultado de uma leitura. A prova de conceito precisa saber tanto o valor
 * quanto o motivo exato quando o Android bloqueia a leitura.
 */
sealed interface Leitura<out T> {
    data class Ok<T>(val valor: T) : Leitura<T>
    data class Falha(val motivo: String) : Leitura<Nothing>
}

data class ServicoAcessibilidade(
    /** Componente no formato "pacote/classe", como o sistema guarda. */
    val componente: String,
    val pacote: String,
    /** Nome do app, ou null quando o pacote não está visível para o SentinelaADB. */
    val rotulo: String?,
    /** true se for app de sistema; null quando não deu para saber. */
    val sistema: Boolean?,
)

data class EstadoDispositivo(
    val momento: Long,
    val opcoesDesenvolvedor: Leitura<Boolean>,
    val depuracaoUsb: Leitura<Boolean>,
    val depuracaoSemFio: Leitura<Boolean>,
    val acessibilidadeLigada: Leitura<Boolean>,
    val servicosPorSettings: Leitura<List<ServicoAcessibilidade>>,
    val servicosPorManager: Leitura<List<ServicoAcessibilidade>>,
)
