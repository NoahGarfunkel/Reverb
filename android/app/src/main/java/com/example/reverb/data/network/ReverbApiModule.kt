package com.example.reverb.data.network

import com.example.reverb.BuildConfig
import com.example.reverb.data.storage.TokenStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.Url
import io.ktor.http.takeFrom
import io.ktor.serialization.kotlinx.json.json

@ContributesTo(AppScope::class)
@BindingContainer
object ReverbApiModule {
    @Provides
    @SingleIn(AppScope::class)
    fun provideReverbApiClient(tokenStore: TokenStore, tokenRefresher: TokenRefresher): HttpClient {
        val apiUrl = Url(BuildConfig.API_BASE_URL)
        return HttpClient(Android) {
            expectSuccess = true
            install(Auth) {
                bearer {
                    loadTokens {
                        tokenStore.getTokens()?.let { BearerTokens(it.accessToken, it.refreshToken) }
                    }
                    sendWithoutRequest { request ->
                        val url = request.url.build()
                        url.protocol == apiUrl.protocol && url.host == apiUrl.host && url.port == apiUrl.port
                    }
                    refreshTokens {
                        tokenRefresher.refresh(this)
                    }
                }
            }
            install(ContentNegotiation) {
                json()
            }
            defaultRequest {
                url { takeFrom(apiUrl) }
            }
        }
    }
}