package com.lobito.feature.chat

/**
 * Abstracción de proveedores de búsqueda web para el Ghost Scraping.
 * Agrega nuevos proveedores sin tocar ChatGhostController.
 */
interface SearchProvider {
    val name: String
    fun buildUrl(query: String): String
    fun matches(url: String): Boolean
}

object GoogleProvider : SearchProvider {
    override val name = "Google"
    override fun buildUrl(query: String) =
        "https://www.google.com/search?q=${query.replace(" ", "+")}&hl=es"
    override fun matches(url: String) = url.contains("google.com")
}

object DuckDuckGoProvider : SearchProvider {
    override val name = "DuckDuckGo"
    override fun buildUrl(query: String) =
        "https://html.duckduckgo.com/html/?q=${query.replace(" ", "+")}"
    override fun matches(url: String) = url.contains("duckduckgo.com")
}

object BraveProvider : SearchProvider {
    override val name = "Brave"
    override fun buildUrl(query: String) =
        "https://search.brave.com/search?q=${query.replace(" ", "+")}"
    override fun matches(url: String) = url.contains("search.brave.com")
}

object WikipediaProvider : SearchProvider {
    override val name = "Wikipedia"
    override fun buildUrl(query: String) =
        "https://es.wikipedia.org/w/index.php?search=${query.replace(" ", "+")}"
    override fun matches(url: String) = url.contains("wikipedia.org")
}

/**
 * Cadena de proveedores con fallback automático.
 * Si el proveedor actual falla, avanza al siguiente.
 */
class SearchProviderChain(
    private val providers: List<SearchProvider> = listOf(
        GoogleProvider,
        DuckDuckGoProvider,
        BraveProvider,
        WikipediaProvider
    )
) {
    fun primary(): SearchProvider = providers.first()

    fun fallbackFor(currentUrl: String): SearchProvider? {
        val currentIndex = providers.indexOfFirst { it.matches(currentUrl) }
        return if (currentIndex >= 0 && currentIndex < providers.size - 1)
            providers[currentIndex + 1]
        else
            null
    }

    fun buildPrimaryUrl(query: String) = primary().buildUrl(query)
}
