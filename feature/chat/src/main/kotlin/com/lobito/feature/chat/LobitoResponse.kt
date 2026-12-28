package com.lobito.feature.chat

sealed class LobitoResponse {
    data class Partial(val chunk: String)                        : LobitoResponse()
    data class Complete(val text: String, val model: String = "") : LobitoResponse()
    data class Error(val message: String)                        : LobitoResponse()
    data class Thinking(val thought: String)                     : LobitoResponse()
}
