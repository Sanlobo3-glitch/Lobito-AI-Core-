package com.lobito.core.utils

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LobitoErrorHandlerTest {

    @Test
    fun `error 429 se clasifica como QUOTA`() {
        val error = LobitoErrorHandler.classify("HTTP 429: Too Many Requests")
        assertThat(error.type).isEqualTo(LobitoErrorHandler.ErrorType.QUOTA)
        assertThat(error.isRetryable).isTrue()
    }

    @Test
    fun `error 404 se clasifica como AI_MODEL`() {
        val error = LobitoErrorHandler.classify("HTTP 404: model not found")
        assertThat(error.type).isEqualTo(LobitoErrorHandler.ErrorType.AI_MODEL)
        assertThat(error.isRetryable).isFalse()
    }

    @Test
    fun `error 401 se clasifica como NETWORK`() {
        val error = LobitoErrorHandler.classify("HTTP 401: API_KEY invalid")
        assertThat(error.type).isEqualTo(LobitoErrorHandler.ErrorType.NETWORK)
        assertThat(error.isRetryable).isFalse()
    }

    @Test
    fun `error timeout es retryable`() {
        val error = LobitoErrorHandler.classify("SocketTimeoutException: timeout")
        assertThat(error.isRetryable).isTrue()
    }

    @Test
    fun `error desconocido es retryable`() {
        val error = LobitoErrorHandler.classify("algo inesperado pasó")
        assertThat(error.type).isEqualTo(LobitoErrorHandler.ErrorType.UNKNOWN)
        assertThat(error.isRetryable).isTrue()
    }

    @Test
    fun `userMessage nunca es blank`() {
        listOf("429", "404", "401", "timeout", "SQLite", "cipher", "random error")
            .forEach { msg ->
                val error = LobitoErrorHandler.classify(msg)
                assertThat(error.userMessage).isNotEmpty()
            }
    }

    @Test
    fun `error SQLite se clasifica como DATABASE`() {
        val error = LobitoErrorHandler.classify("SQLiteException: database is locked")
        assertThat(error.type).isEqualTo(LobitoErrorHandler.ErrorType.DATABASE)
    }
}
