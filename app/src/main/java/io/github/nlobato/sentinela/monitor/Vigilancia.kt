package io.github.nlobato.sentinela.monitor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ponto central do processo: último estado conhecido e registro de mudanças.
 *
 * O serviço de vigia (E1-06) e a tela usam o mesmo objeto. Quem perceber a mudança
 * primeiro registra; o outro encontra o estado já atualizado e não duplica (E1-05).
 *
 * O registro vive só enquanto o processo existe. O histórico persistente é o E1-08.
 */
object Vigilancia {

    private val _estado = MutableStateFlow<EstadoDispositivo?>(null)
    val estado: StateFlow<EstadoDispositivo?> = _estado.asStateFlow()

    private val _registro = MutableStateFlow<List<String>>(emptyList())
    val registro: StateFlow<List<String>> = _registro.asStateFlow()

    /**
     * Relê o estado e registra o que mudou desde a última leitura.
     * Na primeira chamada só guarda a linha de base.
     */
    @Synchronized
    fun atualizar(leitor: LeitorDeEstado, sufixo: String = ""): List<Mudanca> {
        val novo = leitor.ler()
        val anterior = _estado.value
        val mudancas = if (anterior == null) emptyList() else Comparador.diferencas(anterior, novo)
        _estado.value = novo
        if (mudancas.isNotEmpty()) {
            val hora = Relatorio.hora(novo.momento)
            _registro.value = mudancas.map { "$hora  ${it.descrever()}$sufixo" } + _registro.value
        }
        return mudancas
    }
}
