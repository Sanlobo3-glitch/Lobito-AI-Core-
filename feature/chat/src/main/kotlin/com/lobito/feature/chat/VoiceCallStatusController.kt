package com.lobito.feature.chat

import android.media.AudioManager
import android.widget.ImageView
import android.widget.TextView

class VoiceCallStatusController(
    private val txtStatus: TextView,
    private val pulseView: ImageView,
    private val audioManager: AudioManager
) {

    fun setStatus(msg: String, speed: Float) {
        txtStatus.text = msg
        animatePulse(speed)
    }

    fun animatePulse(speed: Float) {
        pulseView.animate()
            .scaleX(1.2f).scaleY(1.2f)
            .setDuration((500 / speed).toLong())
            .withEndAction {
                pulseView.animate()
                    .scaleX(1f).scaleY(1f)
                    .setDuration((500 / speed).toLong())
                    .start()
            }.start()
    }

    fun muteSystemSounds(mute: Boolean) {
        val mode = if (mute) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        audioManager.adjustStreamVolume(AudioManager.STREAM_SYSTEM, mode, 0)
        audioManager.adjustStreamVolume(AudioManager.STREAM_NOTIFICATION, mode, 0)
    }
}
