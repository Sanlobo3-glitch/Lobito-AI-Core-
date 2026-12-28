package com.lobito.core.network.di

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor que bloquea requests a dominios no autorizados.
 * Lanza SecurityException antes de abrir la conexión — no hay fuga de datos.
 * Internal: visible dentro del módulo core:network y sus tests.
 */
internal class DomainGuardInterceptor(
    private val allowedHosts: Set<String>
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val host = chain.request().url.host
        val isAllowed = allowedHosts.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
        if (!isAllowed) {
            throw SecurityException("LobitoSecurity: host bloqueado — $host")
        }
        return chain.proceed(chain.request())
    }
}
