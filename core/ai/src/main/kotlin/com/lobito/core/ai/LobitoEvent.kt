package com.lobito.core.ai

sealed class LobitoEvent {
    // 🌐 Navegación y Búsqueda
    data class PageLoaded(val url: String, val title: String) : LobitoEvent()
    data class PageLeft(val url: String, val timeSpentMs: Long) : LobitoEvent()
    data class TabOpened(val url: String, val isIncognito: Boolean) : LobitoEvent()
    data class SearchPerformed(val query: String) : LobitoEvent()
    
    // 📍 UBICACIÓN (SICP GLOBAL)
    data class LocationUpdated(val city: String, val lat: Double, val lon: Double) : LobitoEvent()

    // 🛡️ Seguridad y Rastreo
    data class DomainBlocked(val domain: String, val reason: String) : LobitoEvent()
    data class ThreatDetected(val url: String, val threatType: String) : LobitoEvent()
    data class TrackerBlocked(val domain: String) : LobitoEvent()
    
    // 📥 Descargas
    data class DownloadStarted(val url: String, val filename: String) : LobitoEvent()
    data class DownloadCompleted(val filename: String, val sizeBytes: Long) : LobitoEvent()
    
    // 🤖 IA y Análisis
    data class AiQuerySent(val query: String, val model: String) : LobitoEvent()
    data class AiResponseReceived(val latencyMs: Long, val model: String) : LobitoEvent()
    data class ImageAnalyzed(val model: String) : LobitoEvent()
    data class ChatMessageSent(val sessionId: String) : LobitoEvent()
    
    // 📱 Sistema
    object ScreenOn : LobitoEvent()
    object ScreenOff : LobitoEvent()
    data class MemoryPressure(val usedMb: Long, val totalMb: Long) : LobitoEvent()
    data class UserInteraction(val type: String, val data: String) : LobitoEvent()
}
