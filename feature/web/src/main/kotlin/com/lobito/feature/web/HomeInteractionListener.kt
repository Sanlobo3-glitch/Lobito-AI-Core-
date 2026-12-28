package com.lobito.feature.web

interface HomeInteractionListener {
    fun navigateToUrlFromHome(url: String)
    fun onUrlSelected(url: String)
    fun onBookmarkSelected(entry: WebEntry)
}
