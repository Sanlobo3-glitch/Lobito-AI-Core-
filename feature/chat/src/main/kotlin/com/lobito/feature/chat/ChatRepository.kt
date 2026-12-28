package com.lobito.feature.chat

import android.content.Context
import android.util.Log
import com.lobito.core.database.ChatMessage
import com.lobito.core.database.ChatSession
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.utils.CryptoManager
import kotlinx.coroutines.flow.Flow

class ChatRepository(context: Context) {
    private val database      = LobitoDatabase.getDatabase(context)
    private val chatDao       = database.chatDao()
    private val sessionDao    = database.sessionDao()
    private val memoryManager = LobitoMemoryManager(context)

    suspend fun getMasterContext(sessionId: String, currentQuery: String): String {
        val recentChat = chatDao.getMessagesBySession(sessionId)
            .map { msg ->
                if (msg.text.isBlank()) return@map msg
                try { msg.copy(text = CryptoManager.decrypt(msg.text)) } catch (e: Exception) { msg }
            }
            .filter { !it.text.startsWith("⚠️") && it.text != "..." && it.text.isNotBlank() }
            .takeLast(15)
        val chatHistory  = recentChat.joinToString("\n") { "${if (it.isUser) "Usuario" else "Lobito"}: ${it.text}" }
        val memories     = memoryManager.searchMemory(currentQuery).take(5).joinToString("\n") { "- ${it.value}" }
        return "[CONTEXTO RECIENTE]\n$chatHistory\n[MEMORIA RELEVANTE]\n$memories"
    }

    suspend fun saveMessage(
        sessionId: String, text: String, isUser: Boolean,
        base64Image: String? = null, isHidden: Boolean = false,
        fileName: String? = null, fileMimeType: String? = null
    ): Long {
        val ts = System.currentTimeMillis()
        val encText = try { CryptoManager.encrypt(text) } catch (e: Exception) {
            Log.e("ChatRepository", "Cifrado: ${e.message}"); text
        }
        if (text != "..." && text.isNotBlank() && !text.startsWith("⚠️") && !isHidden)
            memoryManager.persist(if (isUser) "user" else "bot", text, sessionId)

        val title = when {
            text.startsWith("[WEB_RESULT]") -> "🔍 Búsqueda web"
            base64Image != null             -> "📷 ${text.take(20)}..."
            fileName    != null             -> "📎 ${fileName.take(20)}..."
            text.isBlank() || text == "..."-> "Nueva conversación"
            else                            -> text.take(40).replace("\n", " ")
        }
        sessionDao.insertSession(ChatSession(id = sessionId, title = title, lastTimestamp = ts))
        val type = if (fileName != null) "DOCUMENT" else if (text.contains("```")) "CODE" else "TEXT"
        return chatDao.insertMessage(ChatMessage(
            sessionId = sessionId, text = encText, isUser = isUser, timestamp = ts,
            base64Image = base64Image, role = if (isUser) "user" else "model",
            type = type, isHidden = isHidden, fileName = fileName, fileMimeType = fileMimeType
        ))
    }

    suspend fun updateStreamingText(id: Long, newText: String) {
        val enc = try { CryptoManager.encrypt(newText) } catch (e: Exception) { newText }
        chatDao.updateMessageText(id, enc)
    }

    suspend fun loadMessages(sessionId: String): List<ChatMessage> =
        chatDao.getMessagesBySession(sessionId).map { msg ->
            if (msg.text.isBlank()) return@map msg
            try { msg.copy(text = CryptoManager.decrypt(msg.text)) } catch (e: Exception) { msg }
        }

    suspend fun deleteMessage(id: Long)         = chatDao.deleteMessageById(id)
    suspend fun deleteSession(sessionId: String) {
        sessionDao.deleteSession(sessionId)
        chatDao.deleteMessagesBySession(sessionId)
    }
    fun getAllSessions(): Flow<List<ChatSession>> = sessionDao.getAllSessions()
}
