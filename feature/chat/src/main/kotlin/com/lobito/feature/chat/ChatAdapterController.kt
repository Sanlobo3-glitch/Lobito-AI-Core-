package com.lobito.feature.chat

import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.database.ChatMessage
import com.lobito.core.utils.ProfileManager
import io.noties.markwon.Markwon

class ChatAdapterController(
    private val activity: AppCompatActivity,
    private val markwon: Markwon,
    private val drawerLayout: DrawerLayout,
    private val welcomeContainer: View,
    private val rvChat: RecyclerView,
    private val rvSelectedFiles: RecyclerView,
    private val onRetry: () -> Unit,
    private val onDeleteMessage: (ChatMessage) -> Unit,
    private val onRemoveFile: (android.net.Uri) -> Unit,
    private val onSessionClick: (com.lobito.core.database.ChatSession) -> Unit,
    private val onDeleteSession: (com.lobito.core.database.ChatSession) -> Unit
) {

    lateinit var chatAdapter: ChatAdapter
    lateinit var selectedFileAdapter: SelectedFileAdapter
    lateinit var historyAdapter: ChatHistoryAdapter

    fun init() {
        val profileUri = ProfileManager.getUserPhoto(activity)

        chatAdapter = ChatAdapter(
            markwon        = markwon,
            tts            = null,
            userProfileUri = profileUri,
            onRetry        = onRetry,
            onLongClick    = { msg, _ -> showChatOptions(msg) }
        )

        selectedFileAdapter = SelectedFileAdapter(mutableListOf()) { uri -> onRemoveFile(uri) }

        historyAdapter = ChatHistoryAdapter(
            sessions      = emptyList(),
            onSessionClick = { session ->
                onSessionClick(session)
                welcomeContainer.visibility = View.GONE
                drawerLayout.closeDrawer(GravityCompat.START)
            },
            onDeleteClick  = { session ->
                AlertDialog.Builder(activity)
                    .setTitle("Eliminar sesión")
                    .setPositiveButton("Eliminar") { _, _ -> onDeleteSession(session) }
                    .show()
            }
        )

        rvChat.apply {
            layoutManager = LinearLayoutManager(activity).apply { stackFromEnd = true }
            adapter = chatAdapter
        }

        rvSelectedFiles.apply {
            layoutManager = LinearLayoutManager(activity, LinearLayoutManager.HORIZONTAL, false)
            adapter = selectedFileAdapter
        }
    }

    fun updateMessages(messages: List<ChatMessage>) {
        val visible = messages.filter { !it.isHidden }
        welcomeContainer.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
        chatAdapter.submitList(visible) {
            if (visible.isNotEmpty() && chatAdapter.itemCount > 0) {
                rvChat.post { rvChat.scrollToPosition(chatAdapter.itemCount - 1) }
            }
        }
    }

    fun updateFiles(uris: List<android.net.Uri>) {
        selectedFileAdapter.updateFiles(uris)
        rvSelectedFiles.visibility = if (uris.isEmpty()) View.GONE else View.VISIBLE
    }

    fun updateSessions(sessions: List<com.lobito.core.database.ChatSession>) {
        historyAdapter.updateSessions(sessions)
    }

    private fun showChatOptions(msg: ChatMessage) {
        AlertDialog.Builder(activity)
            .setItems(arrayOf("Copiar", "Eliminar")) { _, which ->
                if (which == 0) {
                    val clipboard = activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                            as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Chat", msg.text))
                } else {
                    onDeleteMessage(msg)
                }
            }.show()
    }
}
