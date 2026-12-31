@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.lobito.feature.chat

import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.database.ChatSession
import com.lobito.core.ui.theme.LobitoTheme
import java.text.SimpleDateFormat
import java.util.*

class ChatHistoryAdapter(
    private var sessions: List<ChatSession>,
    private val onSessionClick: (ChatSession) -> Unit,
    private val onDeleteClick: (ChatSession) -> Unit
) : RecyclerView.Adapter<ChatHistoryAdapter.ViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy - hh:mm a", Locale("es", "US"))
    private var allSessions: List<ChatSession> = sessions
    private var currentQuery = ""

    fun updateSessions(newSessions: List<ChatSession>) {
        allSessions = newSessions.sortedByDescending { it.lastTimestamp }
        filter(currentQuery)
    }

    fun filter(q: String) {
        currentQuery = q
        sessions = if (q.isEmpty()) allSessions
        else allSessions.filter { it.title.contains(q, ignoreCase = true) }
        notifyDataSetChanged()
    }

    class ViewHolder(val compose: ComposeView) : RecyclerView.ViewHolder(compose) {
        var session by mutableStateOf<ChatSession?>(null)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val compose = ComposeView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }
        val holder = ViewHolder(compose)
        compose.setContent {
            LobitoTheme(darkTheme=true) {
                val s = holder.session ?: return@LobitoTheme
                Row(Modifier.fillMaxWidth().clickable {
                    compose.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    onSessionClick(s)
                }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (s.title.isNullOrBlank()) "Conversación nueva" else s.title,
                            color = Color(0xFF1A1A22), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(dateFormat.format(Date(s.lastTimestamp)), color = Color(0xFF9999A3), fontSize = 11.sp)
                    }
                    IconButton(onClick = {
                        compose.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        onDeleteClick(s)
                    }, Modifier.size(32.dp)) {
                        Icon(painterResource(android.R.drawable.ic_menu_delete), null, tint = Color(0xFF9999A3))
                    }
                }
            }
        }
        return holder
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) { holder.session = sessions[position] }
    override fun getItemCount() = sessions.size
}
