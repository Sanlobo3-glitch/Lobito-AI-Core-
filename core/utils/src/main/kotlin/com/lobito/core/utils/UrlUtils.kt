package com.lobito.core.utils

import android.content.Context
import java.net.URLEncoder

object UrlUtils {

    fun formatUrl(input: String, context: Context): String {
        val trimmed = input.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://") || trimmed.startsWith("file:///")) {
            return trimmed
        }
        if (trimmed.contains(".") && !trimmed.contains(" ")) {
            return "https://$trimmed"
        }
        return "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
    }

    fun isValidUrl(url: String): Boolean =
        url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file:///")

    fun normalizeUrl(url: String): String {
        val t = url.trim()
        return when {
            t.startsWith("http://") || t.startsWith("https://") || t.startsWith("file:///") -> t
            t.contains(".") && !t.contains(" ") -> "https://$t"
            else -> "https://www.google.com/search?q=" + URLEncoder.encode(t, "UTF-8")
        }
    }
}
