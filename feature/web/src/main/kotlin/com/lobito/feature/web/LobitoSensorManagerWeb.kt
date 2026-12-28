package com.lobito.feature.web

import android.content.Context

object LobitoSensorManagerWeb {

    enum class EventType {
        UI_INTERACTION, NETWORK_SECURITY, PAGE_LOAD, DOWNLOAD,
        TAB_EVENT, SEARCH_EVENT, SECURITY_EVENT, AI_EVENT, AI_PERFORMANCE, AI_ERROR
    }

    fun init(context: Context) {}
    fun start() {}
    fun stop() {}
    fun track(eventType: EventType, tag: String, value: Any = "") {}
    fun track(context: Context, eventType: EventType, tag: String, value: Any = "") {}
}
