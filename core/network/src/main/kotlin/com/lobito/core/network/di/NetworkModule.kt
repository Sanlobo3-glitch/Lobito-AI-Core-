package com.lobito.core.network.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager
import java.security.cert.X509Certificate

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // Dominios autorizados — cualquier request fuera de esta lista es bloqueado
    private val ALLOWED_HOSTS = setOf(
        "generativelanguage.googleapis.com",
        "storage.googleapis.com",
        "api.openweathermap.org"
    )

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .hostnameVerifier { hostname, _ ->
            ALLOWED_HOSTS.any { allowed ->
                hostname == allowed || hostname.endsWith(".${"$"}allowed")
            }
        }
        .addInterceptor(DomainGuardInterceptor(ALLOWED_HOSTS))
        .build()
}

