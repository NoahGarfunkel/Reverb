package com.example.reverb.data.network

import com.example.reverb.BuildConfig
import com.example.reverb.data.storage.TokenStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url

private val apiUrl = Url(BuildConfig.API_BASE_URL)

@SingleIn(AppScope::class)
@Inject
class SessionApiClientFactory internal constructor(
    private val tokenStore: TokenStore,
    private val tokenRefresher: KtorBearerTokenRefresher,
    private val engineFactory: HttpClientEngineFactory<*> = Android
) {
    fun create(sessionId: String): HttpClient = HttpClient(engineFactory) {
        configureApi()
        install(Auth) {
            reAuthorizeOnResponse { response ->
                response.status == HttpStatusCode.Unauthorized && isApiOrigin(response.call.request.url)
            }
            bearer {
                cacheTokens = false
                loadTokens {
                    tokenStore.getSessionTokens(sessionId)?.let {
                        BearerTokens(it.accessToken, it.refreshToken)
                    }
                }
                sendWithoutRequest { request ->
                    isApiOrigin(request.url.build())
                }
                refreshTokens {
                    tokenRefresher.refresh(sessionId, this)
                }
            }
        }
    }
}

private fun isApiOrigin(url: Url): Boolean {
    return url.protocol == apiUrl.protocol && url.host == apiUrl.host && url.port == apiUrl.port
}
