package com.lobito.feature.chat

import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.lobito.core.utils.IntelligenceParser

class ChatMessageController(
    private val activity: AppCompatActivity,
    private val welcomeContainer: View,
    private val ghostController: ChatGhostController,
    private val onSaveUserMessage: (String) -> Unit,
    private val onSendMessage: (String, Boolean, Boolean) -> Unit,
    private val onShowGhostMonitor: () -> Unit
) {

    var isGemini3Active  = false
    var isGemini3Pending = false
    var isWebSearchPending = false
    var pendingUserText  = ""

    fun sendMessage(rawInput: String, hasFiles: Boolean): Boolean {
        if (rawInput.isEmpty() && !hasFiles) return false
        welcomeContainer.visibility = View.GONE
        dispatchMessage(
            rawText      = if (rawInput.isEmpty()) "Analiza esto" else rawInput,
            forceGemini3 = isGemini3Active
        )
        return true
    }

    fun dispatchMessage(rawText: String, forceGemini3: Boolean = false) {
        val (text, flagG3, _) = IntelligenceParser.extractFlags(rawText)
        val useG3 = forceGemini3 || flagG3
        val cmd   = IntelligenceParser.parseCommand(text)

        if (cmd?.startsWith("action_web_search:") == true) {
            val query = cmd.substringAfter("action_web_search:").trim()
            isGemini3Pending   = useG3
            isWebSearchPending = true
            pendingUserText    = text

            onSaveUserMessage(text)
            onShowGhostMonitor()

            Log.d("LOBITO_DEBUG", "Iniciando monitor web para: $query")

            ghostController.webSearchHandler.postDelayed(ghostController.webSearchTimeout, 45000L)
            ghostController.startGhostScraping(
                SearchProviderChain().buildPrimaryUrl(query),
                pendingUserText
            )
        } else {
            onSendMessage(text, useG3, ghostController.isGhostChatMode)
        }
    }

    fun handleWebContent(webContent: String) {
        val prompt = pendingUserText.ifBlank { "Analiza esto" }
        val msg    = prompt + "\n\n[Contexto web]:\n" + webContent.take(2000)
        dispatchMessage(msg, forceGemini3 = isGemini3Pending)
        isWebSearchPending = false
        isGemini3Pending   = false
        pendingUserText    = ""
    }
}
