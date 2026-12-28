package com.lobito.feature.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.HapticFeedbackConstants
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.database.ChatSession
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
        sessions = if (q.isEmpty()) {
            allSessions
        } else {
            allSessions.filter { it.title.contains(q, ignoreCase = true) }
        }
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.session_preview)
        val subtitle: TextView = view.findViewById(R.id.session_date)
        val deleteButton: ImageButton = view.findViewById(R.id.btn_delete_session)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_session_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val session = sessions[position]
        holder.title.text = if (session.title.isNullOrBlank()) "Conversación nueva" else session.title
        holder.subtitle.text = dateFormat.format(Date(session.lastTimestamp))

        holder.itemView.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onSessionClick(session)
        }
        holder.deleteButton.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onDeleteClick(session)
        }
    }

    override fun getItemCount() = sessions.size
}
