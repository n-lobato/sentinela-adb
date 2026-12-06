package io.github.nlobato.sentinela.vigia

import android.content.Context
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.ListaPermitida
import io.github.nlobato.sentinela.monitor.Mudanca
import io.github.nlobato.sentinela.monitor.PoliticaDeAlertas
import io.github.nlobato.sentinela.monitor.Vigilancia

/**
 * Único caminho de verificação, usado pela vigia e pela tela:
 * relê, registra o que mudou (E1-05) e alerta quando a política mandar (E1-07).
 * Quem perceber primeiro alerta; o outro não encontra mudança e não repete.
 */
object Verificacao {

    fun executar(contexto: Context, leitor: LeitorDeEstado, sufixo: String = ""): List<Mudanca> {
        val mudancas = Vigilancia.atualizar(leitor, sufixo)
        if (mudancas.isNotEmpty()) {
            val lista = ListaPermitida(contexto)
            // Sem configuração inicial, nenhum serviço é considerado permitido.
            val permitidos = if (lista.configurada()) lista.componentes() else emptySet()
            val alertas = PoliticaDeAlertas.decidir(mudancas, permitidos, PreferenciasAlertas(contexto).silenciados())
            Alertas.notificar(contexto, alertas)
        }
        return mudancas
    }
}
