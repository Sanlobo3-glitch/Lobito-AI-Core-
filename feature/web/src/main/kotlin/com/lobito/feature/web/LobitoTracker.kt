package com.lobito.feature.web
import android.content.Context
object LobitoTracker {
    fun LobitoTracker.track(context: Context, event: EventType, data: Map<String, Any?> = emptyMap()) {}
    fun LobitoTracker.track(context: Context, event: EventType, url: String = "", extra: String = "") {}
}
