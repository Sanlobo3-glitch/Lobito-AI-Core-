package com.lobito.feature.chat

import com.lobito.core.ui.theme.LobitoColors

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.lobito.core.database.ChatMessage

class GeminiChatAdapter : RecyclerView.Adapter<GeminiChatAdapter.VH>() {

    private val items = mutableListOf<ChatMessage>()
    private var markwon: io.noties.markwon.Markwon? = null

    class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        if (markwon == null) {
            markwon = io.noties.markwon.Markwon.builder(parent.context).build()
        }
        
        // Usamos un TextView con esteroides de padding y diseño limpio para la consola
        val textView = TextView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(32, 20, 32, 20)
            setTextIsSelectable(true)
            textSize = 14f
        }
        return VH(textView)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        
        // Cambiamos el estilo o color de fondo sutilmente según el rol del mensaje
        when {
            item.role == "system" -> {
                h.tv.setBackgroundColor(0x1A00FF00.toInt()) // Tinte verde suave para logs de sistema
                h.tv.setTextColor(0xFF00FF00.toInt()) // Texto verde terminal
                h.tv.text = item.text
            }
            item.isUser -> {
                h.tv.setBackgroundColor(0x0AFFFFFF.toInt()) // Tinte blanco sutil para el usuario
                h.tv.setTextColor(0xFFFFFFFF.toInt())
                h.tv.text = item.text
            }
            else -> {
                h.tv.setBackgroundColor(0) // Transparente para la IA
                h.tv.setTextColor(0xFFE0E0E0.toInt())
                // Renderizamos con Markwon para soportar negritas, listas y tablas del ADN
                markwon?.setMarkdown(h.tv, item.text)
            }
        }
    }

    override fun getItemCount() = items.size

    fun addMessage(msg: ChatMessage) {
        items.add(msg)
        notifyItemInserted(items.size - 1)
    }

    fun updateLastMessageContent(text: String) {
        if (items.isEmpty()) return
        val last = items.last()
        items[items.size - 1] = last.copy(text = text)
        notifyItemChanged(items.size - 1)
    }

    fun clearMessages() {
        items.clear()
        notifyDataSetChanged()
    }
}
