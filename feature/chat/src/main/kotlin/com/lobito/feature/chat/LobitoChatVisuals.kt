package com.lobito.feature.chat

import android.graphics.Color

object LobitoChatVisuals {
    fun getThinkingPulseColor(progress: Float): Int {
        return Color.rgb(
            (255 * (1 - progress)).toInt().coerceIn(0, 255),
            (255 * progress).toInt().coerceIn(0, 255),
            0
        )
    }
}
