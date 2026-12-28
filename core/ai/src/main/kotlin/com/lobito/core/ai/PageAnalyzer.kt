package com.lobito.core.ai

object PageAnalyzer {

    data class PageAnalysis(
        val url: String,
        val title: String,
        val category: String,
        val language: String,
        val readingTimeMin: Int,
        val topics: List<String>,
        val riskLevel: SecurityAgent.ThreatLevel
    )

    fun analyze(url: String, title: String, content: String): PageAnalysis {
        return PageAnalysis(
            url = url,
            title = title,
            category = detectCategory(title, content),
            language = detectLanguage(content),
            readingTimeMin = estimateReadingTime(content),
            topics = extractTopics(title + " " + content),
            riskLevel = SecurityAgent.analyzeUrl(url)
        )
    }

    private fun detectCategory(title: String, content: String): String {
        val text = (title + " " + content).lowercase()
        return when {
            text.containsAny("noticias", "news", "titular", "periodico") -> "📰 Noticias"
            text.containsAny("tutorial", "como hacer", "how to", "guia") -> "📚 Tutorial"
            text.containsAny("youtube", "video", "watch", "stream") -> "🎬 Video"
            text.containsAny("tienda", "comprar", "precio", "shop", "buy") -> "🛍️ Compras"
            text.containsAny("github", "codigo", "developer", "api", "kotlin") -> "💻 Tecnología"
            text.containsAny("musica", "cancion", "album", "spotify") -> "🎵 Música"
            text.containsAny("deporte", "futbol", "basket", "sport") -> "⚽ Deportes"
            text.containsAny("receta", "cocina", "ingrediente", "food") -> "🍳 Gastronomía"
            text.containsAny("viaje", "hotel", "vuelo", "travel") -> "✈️ Viajes"
            else -> "🌐 General"
        }
    }

    private fun detectLanguage(content: String): String {
        val sample = content.take(500).lowercase()
        return when {
            sample.containsAny("que", "para", "como", "esto", "tiene") -> "es"
            sample.containsAny("the", "and", "for", "with", "this") -> "en"
            sample.containsAny("que", "pour", "avec", "dans", "est") -> "fr"
            sample.containsAny("die", "und", "der", "das", "ist") -> "de"
            else -> "unknown"
        }
    }

    private fun estimateReadingTime(content: String): Int {
        val wordCount = content.trim().split("\\s+".toRegex()).size
        return maxOf(1, wordCount / 200)
    }

    private fun extractTopics(text: String): List<String> {
        val topicMap = mapOf(
            "tecnología" to listOf("android", "kotlin", "java", "python", "api", "github", "codigo"),
            "noticias" to listOf("noticias", "news", "breaking", "titular", "periodico"),
            "finanzas" to listOf("bitcoin", "crypto", "bolsa", "finanzas", "inversion", "dolar"),
            "deportes" to listOf("futbol", "basket", "deporte", "sport", "liga", "champions"),
            "ciencia" to listOf("ciencia", "investigacion", "estudio", "nasa", "espacio"),
            "salud" to listOf("salud", "medico", "hospital", "enfermedad", "tratamiento"),
            "entretenimiento" to listOf("pelicula", "serie", "netflix", "youtube", "musica")
        )
        val lower = text.lowercase()
        return topicMap.filter { (_, keywords) ->
            keywords.any { lower.contains(it) }
        }.keys.toList()
    }

    private fun String.containsAny(vararg terms: String): Boolean =
        terms.any { this.contains(it) }
}
