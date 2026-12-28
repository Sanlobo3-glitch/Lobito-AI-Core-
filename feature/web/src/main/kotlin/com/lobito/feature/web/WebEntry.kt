package com.lobito.feature.web
data class WebEntry(
    val url: String,
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val faviconByteArray: ByteArray? = null
)
