package com.lobito.feature.chat
import android.net.Uri

data class LobitoRequest(
    val text:         String,
    val files:        List<Uri>   = emptyList(),
    val sessionId:    String      = "",
    val mode:         RequestMode = RequestMode.CHAT,
    val isGeminiPro:  Boolean     = false,
    val isHidden:     Boolean     = false
)
