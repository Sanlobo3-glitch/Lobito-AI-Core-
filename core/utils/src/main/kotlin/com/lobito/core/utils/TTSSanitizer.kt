package com.lobito.core.utils

import java.text.Normalizer

object TTSSanitizer {
    /**
     * RICHARD: Limpieza profunda para eliminar "acento sobre acento" y basura de Markwon.
     */
    fun sanitize(text: String): String {
        if (text.isBlank()) return ""

        var t = text
        try {
            // 1. Normalización de Caracteres (NFC) - Une tildes con letras
            t = Normalizer.normalize(t, Normalizer.Form.NFC)

            t = t
                // 2. Eliminar bloques de código e instrucciones de acción
                .replace(Regex("(?s)```.*?```"), " ")
                .replace(Regex("\\[ACTION_.*?\\]"), "")

                // 3. LIMPIEZA TOTAL DE MARKDOWN (Markwon/Marvel)
                .replace(Regex("[*#_~`>|]"), " ")

                // 4. Quitar enlaces pero dejar el texto legible
                .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")

                // 5. Eliminar entidades HTML y símbolos técnicos
                .replace(Regex("&[a-zA-Z0-9#]+;"), " ")
                .replace(Regex("[\\-+=/\\\\{}<>]"), " ")

                // 6. FILTRO RADICAL DE ACENTOS HUÉRFANOS
                .replace(Regex("[\\u0300-\\u036f]"), "")

                // 7. Eliminar caracteres no imprimibles o de control
                .replace(Regex("[\\p{Cntrl}&&[^\\n\\t\\r]]"), "")

                // 8. Filtro de Emojis
                .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\u2600-\\u27BF]"), "")

                // 9. Normalización de espacios
                .replace(Regex("\\s+"), " ")
                .trim()

        } catch (e: Exception) {
            return text
        }
        return if (t.isEmpty()) "Mensaje recibido" else t
    }

    /**
     * Mantiene compatibilidad con ChatAdapter
     */
    fun clean(text: String): String {
        return sanitize(text)
    }
}
