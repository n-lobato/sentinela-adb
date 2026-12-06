package io.github.nlobato.sentinela.vigia

import android.content.Context

/** Lembra se o usuário ligou a vigia, para religar no boot e ao abrir o app. */
class PreferenciasVigia(context: Context) {

    private val prefs = context.getSharedPreferences("vigia", Context.MODE_PRIVATE)

    fun ligada(): Boolean = prefs.getBoolean(CHAVE, false)

    fun definir(ligada: Boolean) {
        prefs.edit().putBoolean(CHAVE, ligada).commit()
    }

    companion object {
        private const val CHAVE = "ligada"
    }
}
