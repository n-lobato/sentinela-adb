package io.github.nlobato.sentinela.vigia

import android.content.Context
import io.github.nlobato.sentinela.monitor.TipoMudanca

/** Itens que o usuário silenciou com "Eu uso isso de propósito". */
class PreferenciasAlertas(context: Context) {

    private val prefs = context.getSharedPreferences("alertas", Context.MODE_PRIVATE)

    fun silenciados(): Set<TipoMudanca> =
        prefs.getStringSet(CHAVE, emptySet()).orEmpty()
            .mapNotNull { nome -> TipoMudanca.entries.firstOrNull { it.name == nome } }
            .toSet()

    fun silenciar(tipo: TipoMudanca) {
        salvar(silenciados() + tipo)
    }

    fun reativarTodos() {
        salvar(emptySet())
    }

    private fun salvar(tipos: Set<TipoMudanca>) {
        prefs.edit().putStringSet(CHAVE, tipos.map { it.name }.toHashSet()).commit()
    }

    companion object {
        private const val CHAVE = "silenciados"
    }
}
