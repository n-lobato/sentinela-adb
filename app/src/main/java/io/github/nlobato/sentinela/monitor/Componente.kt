package io.github.nlobato.sentinela.monitor

/**
 * O Android escreve o mesmo serviço de duas formas:
 * - Settings.Secure: "pacote/pacote.subpacote.Classe" (forma completa)
 * - AccessibilityManager: "pacote/.subpacote.Classe" (forma curta)
 *
 * Comparar o texto puro faria o mesmo serviço parecer dois diferentes,
 * gerando alerta falso na lista permitida. Achado no teste do G7 Power (etapa 0).
 *
 * Implementação em Kotlin puro, com a mesma regra do ComponentName.unflattenFromString,
 * para poder ser testada sem aparelho.
 */
object Componente {

    /** Devolve a forma completa, ou null se o texto não tiver o formato "pacote/classe". */
    fun normalizar(bruto: String): String? {
        val texto = bruto.trim()
        val barra = texto.indexOf('/')
        if (barra <= 0 || barra == texto.length - 1) return null
        val pacote = texto.substring(0, barra)
        val classe = texto.substring(barra + 1)
        val classeCompleta = if (classe.startsWith(".")) pacote + classe else classe
        return "$pacote/$classeCompleta"
    }

    /** Pacote do componente, ou null se o formato for inválido. */
    fun pacote(bruto: String): String? = normalizar(bruto)?.substringBefore('/')

    fun mesmoServico(a: String, b: String): Boolean {
        val na = normalizar(a) ?: return false
        val nb = normalizar(b) ?: return false
        return na == nb
    }
}
