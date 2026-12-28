package com.lobito.core.ai

import android.content.Context

object AccessibilityController {

    private var talkBackEnabled = false
    private var highContrastEnabled = false
    private var largeFontEnabled = false

    fun init(context: Context) {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE)
            as android.view.accessibility.AccessibilityManager
        talkBackEnabled = am.isEnabled && am.isTouchExplorationEnabled
    }

    fun isTalkBackActive() = talkBackEnabled
    fun isHighContrastActive() = highContrastEnabled

    fun setHighContrast(enabled: Boolean) {
        highContrastEnabled = enabled
        KnowledgeStore.learnPreference("high_contrast", enabled.toString())
    }

    fun setLargeFont(enabled: Boolean) {
        largeFontEnabled = enabled
        KnowledgeStore.learnPreference("large_font", enabled.toString())
    }

    fun getAccessibilityScript(): String = """
        (function() {
            if (${talkBackEnabled}) {
                document.querySelectorAll('img:not([alt])').forEach(function(img) {
                    img.alt = 'Imagen sin descripción';
                });
            }
            if (${highContrastEnabled}) {
                document.body.style.filter = 'contrast(1.5)';
            }
            if (${largeFontEnabled}) {
                document.body.style.fontSize = '120%';
            }
        })();
    """.trimIndent()

    fun getSummary(): String = buildString {
        appendLine("♿ ACCESIBILIDAD")
        appendLine("TalkBack: ${if (talkBackEnabled) "✅" else "❌"}")
        appendLine("Alto contraste: ${if (highContrastEnabled) "✅" else "❌"}")
        appendLine("Fuente grande: ${if (largeFontEnabled) "✅" else "❌"}")
    }
}
