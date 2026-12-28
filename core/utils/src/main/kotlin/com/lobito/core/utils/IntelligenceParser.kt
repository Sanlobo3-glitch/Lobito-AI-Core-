package com.lobito.core.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.util.*

object IntelligenceParser {
    private const val THINK_START = "<think>"
    private const val THINK_END   = "</think>"

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun needsRealTimeData(text: String): Boolean {
        val q = text.lowercase(Locale.getDefault()).trim()

        val hardwareOrShort = listOf("linterna", "bateria", "pila", "hora", "fecha", "quien eres", "hola", "dime")
        if (hardwareOrShort.any { q.contains(it) } && q.length < 30) return false

        if (parseMusicYouTube(q) != null || parseMusicSpotify(q) != null) return false
        if (parseAppLaunch(q) != null) return false

        val explicitSearch = listOf("busca", "buscar", "investiga", "averigua", "googlea", "search", "noticias de hoy")
        val isExplicit = explicitSearch.any { q.startsWith(it) }

        val volatileData = listOf("precio del dolar", "dolar bcv", "tasa del dia", "clima en", "precio de hoy de")
        val isVolatile = volatileData.any { q.contains(it) }

        return isExplicit || isVolatile
    }

    fun parseCommand(text: String): String? {
        val (qRaw, _, _) = extractFlags(text)
        val q = qRaw.lowercase(Locale.getDefault()).trim()
        if (q.isEmpty()) return null

        parseSave(text)?.let   { return "action_save:$it" }
        parseSearch(text)?.let { return "action_memory_search:$it" }
        parseAgenda(text)?.let { return "action_agenda" }

        parseMusicYouTube(q)?.let  { return "action_youtube_music:$it" }
        parseMusicSpotify(q)?.let  { return "action_spotify_music:$it" }

        parseAppLaunch(q)?.let     { return "action_open_app:$it" }

        if (needsRealTimeData(q)) {
            val queryClean = q.replace(Regex("(?i)busca|buscar en la web|googlea|averigua"), "").trim()
            return "action_web_search:$queryClean"
        }

        if (q.contains("linterna") || q.contains("luz")) return if(q.contains("apaga")) "action_torch_off" else "action_torch_on"
        if (q.contains("bateria") || q.contains("pila")) return "action_get_battery"
        if (q.contains("hora")) return "action_get_time"
        return null
    }

    fun splitThinking(text: String): Pair<String, String> {
        if (!text.contains(THINK_START)) return Pair("", text)
        val parts = text.split(THINK_END)
        return if (parts.size >= 2) {
            val thought = parts[0].replace(THINK_START, "").trim()
            val response = parts.subList(1, parts.size).joinToString(THINK_END).trim()
            Pair(thought, response)
        } else {
            Pair("", text.replace(THINK_START, "").replace(THINK_END, "").trim())
        }
    }

    fun extractFlags(text: String): Triple<String, Boolean, Boolean> {
        var clean = text
        val g3      = clean.contains("/gemini3",  ignoreCase = true)
        val noThink = clean.contains("/no_think", ignoreCase = true)
        clean = clean.replace("/gemini3","",ignoreCase=true).replace("/no_think","",ignoreCase=true).trim()
        return Triple(clean, g3, noThink)
    }

    fun cleanForSpeech(text: String): String {
        if (text.isBlank()) return ""
        val (_, realResponse) = splitThinking(text)
        return realResponse
            .replace(Regex("(?i)__WEB_SEARCH__Analizado:.*"), "")
            .replace(Regex("```[\\s\\S]*?```"), "")
            .replace(Regex("\\*\\*|\\*|_|#"), " ")
            .replace(Regex("\\n+"), ". ")
            .trim()
    }

    private fun parseMusicYouTube(q: String) = if(q.contains("youtube")) q.replace("youtube","").trim() else null
    private fun parseMusicSpotify(q: String) = if(q.contains("spotify")) q.replace("spotify","").trim() else null
    private fun parseAppLaunch(q: String) = if(q.startsWith("abre")) q.replace("abre","").trim() else null
    private fun parseSave(t: String) = if(t.contains("guarda")) t else null
    private fun parseSearch(t: String) = if(t.contains("busca en tu memoria")) t else null
    private fun parseAgenda(t: String) = if(t.contains("agenda")) t else null
}
