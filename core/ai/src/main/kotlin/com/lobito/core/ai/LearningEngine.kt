package com.lobito.core.ai

import android.content.Context

// ─────────────────────────────────────────────────────────────────
//  📚 LearningEngine — Extrae y persiste aprendizajes automáticos
//  Aprende nombre, profesión, preferencias, correcciones y hábitos
// ─────────────────────────────────────────────────────────────────

enum class LearningType {
    USER_FACT, PREFERENCE, CORRECTION, DOMAIN_KNOWLEDGE, USAGE_PATTERN
}

data class LearningItem(
    val type:       LearningType,
    val key:        String,
    val value:      String,
    val confidence: Float   // 0..1
)

class LearningEngine(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("lobito_learning", Context.MODE_PRIVATE)
    }

    // ── API pública ───────────────────────────────────────────────

    /** Analiza el mensaje del usuario y persiste lo aprendido */
    fun learnFromMessage(userText: String) {
        val items = extract(userText.lowercase().trim(), userText)
        items.filter { it.confidence >= 0.7f }.forEach { apply(it) }
    }

    /** Registra que el usuario usó una feature */
    fun trackUsage(feature: String) {
        val count = prefs.getInt("usage_$feature", 0)
        prefs.edit().putInt("usage_$feature", count + 1).apply()
    }

    /** Resumen legible de lo que Lobito sabe del usuario */
    fun getInsight(): String {
        return buildString {
            val name = prefs.getString("fact_nombre", null)
            appendLine("👤 ${name ?: "Usuario"}")

            val prof = prefs.getString("fact_profesión", null)
            if (prof != null) appendLine("💼 $prof")

            val format = prefs.getString("pref_formato", null)
            val idioma = prefs.getString("pref_idioma", null)
            if (format != null || idioma != null) {
                append("⚙️ Preferencias: ")
                if (format != null) append("formato=$format ")
                if (idioma != null) append("idioma=$idioma")
                appendLine()
            }

            val topUsage = getAllUsage().maxByOrNull { it.value }
            if (topUsage != null) appendLine("🔥 Usa más: ${topUsage.key} (${topUsage.value}x)")

            val facts = getAllFacts().filter { (k, _) -> k != "nombre" && k != "profesión" }
            if (facts.isNotEmpty()) appendLine("🧠 ${facts.entries.take(3).joinToString(", ") { "${it.key}: ${it.value}" }}")
        }.trim()
    }

    /** Recupera preferencia guardada */
    fun getPreference(key: String): String? = prefs.getString("pref_$key", null)

    /** Recupera hecho aprendido del usuario */
    fun getFact(key: String): String? = prefs.getString("fact_$key", null)

    // ── Extracción de aprendizajes ────────────────────────────────

    private fun extract(lower: String, original: String): List<LearningItem> {
        val items = mutableListOf<LearningItem>()

        // ── Nombre ────────────────────────────────────────────────
        listOf(Regex("me llamo ([\\w]+)"), Regex("mi nombre es ([\\w]+)")).forEach { regex ->
            regex.find(lower)?.groupValues?.get(1)?.takeIf { it.length > 2 }?.let { name ->
                items += LearningItem(LearningType.USER_FACT, "nombre", name.replaceFirstChar { it.uppercase() }, 0.95f)
            }
        }

        // ── Profesión ─────────────────────────────────────────────
        mapOf(
            "desarrollador" to "Desarrollador Android",
            "programador"   to "Programador",
            "ingeniero"     to "Ingeniero",
            "diseñador"     to "Diseñador",
            "estudiante"    to "Estudiante",
            "emprendedor"   to "Emprendedor"
        ).forEach { (kw, prof) ->
            if (lower.contains("soy $kw") || lower.contains("trabajo como $kw"))
                items += LearningItem(LearningType.USER_FACT, "profesión", prof, 0.9f)
        }

        // ── Edad ──────────────────────────────────────────────────
        Regex("tengo (\\d+) años").find(lower)?.groupValues?.get(1)?.let { age ->
            items += LearningItem(LearningType.USER_FACT, "edad", age, 0.95f)
        }

        // ── Preferencias de formato ───────────────────────────────
        listOf(
            "prefiero respuestas cortas"  to ("formato" to "corto"),
            "respuestas más cortas"       to ("formato" to "corto"),
            "sé más conciso"              to ("formato" to "corto"),
            "respuestas más largas"       to ("formato" to "largo"),
            "más detalle"                 to ("detalle" to "alto"),
            "responde en inglés"          to ("idioma"  to "inglés"),
            "usa bullet points"           to ("formato" to "bullets"),
            "sin bullet points"           to ("formato" to "sin_bullets"),
            "siempre en kotlin"           to ("lenguaje_código" to "kotlin"),
            "dame ejemplos siempre"       to ("estilo"  to "con_ejemplos")
        ).forEach { (trigger, pref) ->
            if (lower.contains(trigger))
                items += LearningItem(LearningType.PREFERENCE, pref.first, pref.second, 0.85f)
        }

        // ── Correcciones ──────────────────────────────────────────
        if (listOf("eso está mal","no es correcto","te equivocaste","no entendiste").any { lower.contains(it) })
            items += LearningItem(LearningType.CORRECTION, "última_corrección", original.take(80), 0.75f)

        // ── Patrones de uso ───────────────────────────────────────
        mapOf("código" to "código","busca" to "web","analiza" to "análisis",
              "traduce" to "traducción","resume" to "resumen").forEach { (kw, feature) ->
            if (lower.contains(kw))
                items += LearningItem(LearningType.USAGE_PATTERN, feature, "1", 1.0f)
        }

        return items
    }

    // ── Persistencia ─────────────────────────────────────────────

    private fun apply(item: LearningItem) {
        val editor = prefs.edit()
        when (item.type) {
            LearningType.USER_FACT        -> editor.putString("fact_${item.key}", item.value)
            LearningType.PREFERENCE       -> editor.putString("pref_${item.key}", item.value)
            LearningType.CORRECTION       -> editor.putString("correction_last", item.value)
            LearningType.DOMAIN_KNOWLEDGE -> editor.putString("knowledge_${System.currentTimeMillis()}", item.value)
            LearningType.USAGE_PATTERN    -> {
                val count = prefs.getInt("usage_${item.key}", 0)
                editor.putInt("usage_${item.key}", count + 1)
            }
        }
        editor.apply()
    }

    private fun getAllFacts(): Map<String, String> =
        prefs.all.filter { it.key.startsWith("fact_") }
            .mapKeys { it.key.removePrefix("fact_") }
            .mapValues { it.value.toString() }

    private fun getAllUsage(): Map<String, Int> =
        prefs.all.filter { it.key.startsWith("usage_") }
            .mapKeys { it.key.removePrefix("usage_") }
            .mapValues { (it.value as? Int) ?: 0 }
}
