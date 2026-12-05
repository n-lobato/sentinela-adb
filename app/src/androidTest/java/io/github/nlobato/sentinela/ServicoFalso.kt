package io.github.nlobato.sentinela

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Serviço de Acessibilidade vazio, só existe no APK de teste.
 * Faz o papel do "app malicioso" que ganhou Acessibilidade.
 */
class ServicoFalso : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
