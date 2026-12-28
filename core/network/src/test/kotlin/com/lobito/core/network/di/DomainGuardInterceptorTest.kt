package com.lobito.core.network.di

import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.junit.Test
import org.junit.Assert.assertThrows

/**
 * Tests para DomainGuardInterceptor.
 * Verifica que solo los dominios de la allowlist pasan,
 * y que cualquier host no autorizado lanza SecurityException
 * antes de abrir la conexión.
 */
class DomainGuardInterceptorTest {

    private val allowedHosts = setOf(
        "generativelanguage.googleapis.com",
        "api.openweathermap.org"
    )
    private val interceptor = DomainGuardInterceptor(allowedHosts)

    // ── Test 1 ─────────────────────────────────────────────────────
    @Test
    fun `host autorizado pasa y retorna response`() {
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1/models")
            .build()
        val expectedResponse = mockk<Response>()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } returns expectedResponse

        val result = interceptor.intercept(chain)

        assertThat(result).isEqualTo(expectedResponse)
    }

    // ── Test 2 ─────────────────────────────────────────────────────
    @Test
    fun `host no autorizado lanza SecurityException`() {
        val request = Request.Builder()
            .url("https://evil.com/steal-data")
            .build()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request

        assertThrows(SecurityException::class.java) {
            interceptor.intercept(chain)
        }
    }

    // ── Test 3 ─────────────────────────────────────────────────────
    @Test
    fun `mensaje de excepcion contiene el hostname bloqueado`() {
        val request = Request.Builder()
            .url("https://malicious.io/exfiltrate")
            .build()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request

        val ex = assertThrows(SecurityException::class.java) {
            interceptor.intercept(chain)
        }
        assertThat(ex.message).contains("malicious.io")
    }

    // ── Test 4 ─────────────────────────────────────────────────────
    @Test
    fun `subdominio de host autorizado es permitido`() {
        val request = Request.Builder()
            .url("https://sub.generativelanguage.googleapis.com/v2/test")
            .build()
        val expectedResponse = mockk<Response>()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } returns expectedResponse

        val result = interceptor.intercept(chain)

        assertThat(result).isEqualTo(expectedResponse)
    }

    // ── Test 5 ─────────────────────────────────────────────────────
    @Test
    fun `host que simula dominio autorizado pero es diferente es bloqueado`() {
        // "generativelanguage.googleapis.com.evil.com" NO es subdominio autorizado
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com.evil.com/steal")
            .build()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request

        assertThrows(SecurityException::class.java) {
            interceptor.intercept(chain)
        }
    }

    // ── Test 6 ─────────────────────────────────────────────────────
    @Test
    fun `segundo host autorizado openweathermap pasa`() {
        val request = Request.Builder()
            .url("https://api.openweathermap.org/data/2.5/forecast")
            .build()
        val expectedResponse = mockk<Response>()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request
        every { chain.proceed(request) } returns expectedResponse

        assertThat(interceptor.intercept(chain)).isEqualTo(expectedResponse)
    }

    // ── Test 7 ─────────────────────────────────────────────────────
    @Test
    fun `lista vacia de hosts bloquea cualquier dominio`() {
        val strictInterceptor = DomainGuardInterceptor(emptySet())
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/test")
            .build()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns request

        assertThrows(SecurityException::class.java) {
            strictInterceptor.intercept(chain)
        }
    }
}
