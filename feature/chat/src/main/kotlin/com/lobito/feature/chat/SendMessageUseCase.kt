package com.lobito.feature.chat

import android.content.Context
import android.net.Uri
import com.lobito.core.ai.CoreEvent
import com.lobito.core.ai.LobitoAIOperations
import com.lobito.core.utils.LobitoConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * SendMessageUseCase — Clean Architecture UseCase para envío de mensajes.
 * Delega a LobitoAIOperations (fachada única de IA).
 */
class SendMessageUseCase(
    private val aiOperations: LobitoAIOperations,
    private val context: Context
) {
    operator fun invoke(
        text:        String,
        fullPrompt:  String,
        files:       List<Uri>   = emptyList(),
        model:       String      = LobitoConfig.MODEL_CHAT,
        isOnline:    Boolean     = true
    ): Flow<LobitoResponse> = flow {
        try {
            aiOperations.process(
                userText   = text,
                fullPrompt = fullPrompt,
                model      = model,
                isOnline   = isOnline
            ).collect { event ->
                when (event) {
                    is CoreEvent.Partial  -> emit(LobitoResponse.Partial(event.chunk))
                    is CoreEvent.Complete -> emit(LobitoResponse.Complete(event.text))
                    is CoreEvent.Error    -> emit(LobitoResponse.Error(event.message))
                    else -> {}
                }
            }
        } catch (e: Exception) {
            emit(LobitoResponse.Error(e.message ?: "Error desconocido"))
        }
    }
}
