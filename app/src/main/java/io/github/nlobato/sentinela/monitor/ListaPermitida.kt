package io.github.nlobato.sentinela.monitor

import android.content.Context

/**
 * Lista de serviços de Acessibilidade que o usuário aceitou.
 *
 * Guardada nas preferências privadas do app (fica só no aparelho e fora do backup,
 * porque allowBackup="false"). Um conjunto pequeno de textos não justifica um banco
 * de dados; o Room entra no histórico (E1-08).
 *
 * Os componentes são sempre guardados na forma completa (E1-01).
 */
class ListaPermitida(context: Context) {

    private val prefs = context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE)

    fun configurada(): Boolean = prefs.getBoolean(CHAVE_CONFIGURADA, false)

    fun componentes(): Set<String> =
        // Cópia: o conjunto devolvido pelo Android não pode ser alterado.
        prefs.getStringSet(CHAVE_COMPONENTES, emptySet())?.toSet() ?: emptySet()

    fun concluirConfiguracao(aceitos: Collection<String>) {
        prefs.edit()
            .putStringSet(CHAVE_COMPONENTES, normalizar(aceitos))
            .putBoolean(CHAVE_CONFIGURADA, true)
            .commit()
    }

    fun aceitar(componente: String) {
        salvar(componentes() + normalizar(listOf(componente)))
    }

    fun remover(componente: String) {
        salvar(componentes().filterNot { Componente.mesmoServico(it, componente) }.toSet())
    }

    /** Volta ao estado de primeira abertura. */
    fun limpar() {
        prefs.edit().clear().commit()
    }

    private fun salvar(componentes: Set<String>) {
        prefs.edit().putStringSet(CHAVE_COMPONENTES, HashSet(componentes)).commit()
    }

    private fun normalizar(componentes: Collection<String>): Set<String> =
        componentes.mapNotNull { Componente.normalizar(it) }.toHashSet()

    companion object {
        private const val ARQUIVO = "lista_permitida"
        private const val CHAVE_CONFIGURADA = "configurada"
        private const val CHAVE_COMPONENTES = "componentes"
    }
}
