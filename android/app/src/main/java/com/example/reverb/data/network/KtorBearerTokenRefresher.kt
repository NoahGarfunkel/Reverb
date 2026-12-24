package com.example.reverb.data.network

import com.example.reverb.data.model.AccessTokenResponse
import com.example.reverb.data.model.RefreshTokenRequest
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.storage.TokenStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.RefreshTokensParams
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

@SingleIn(AppScope::class)
@Inject
class KtorBearerTokenRefresher(
    private val tokenStore: TokenStore
) {
    /**
     * Returns replacement bearer tokens, or null so Ktor does not retry the original unauthorized request.
     *
     * Null means old/refresh tokens are unavailable, the refresh endpoint rejected the credentials,
     * or stored credentials changed before refreshed tokens could be saved.
     */
    suspend fun refresh(sessionId: String, refreshTokensParams: RefreshTokensParams): BearerTokens? {
        val oldTokens = refreshTokensParams.oldTokens ?: return null
        val refreshToken = oldTokens.refreshToken ?: return null
        val tokensToRefresh = TokenPair(oldTokens.accessToken, refreshToken)

        val response = try {
            refreshTokensParams.client.post("auth/refresh") {
                attributes.put(AuthCircuitBreaker, Unit)
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(tokensToRefresh.refreshToken))
            }.body<AccessTokenResponse>()
        } catch (exception: ClientRequestException) {
            if (exception.response.status != HttpStatusCode.Unauthorized) throw exception

            tokenStore.clearSessionCredentials(sessionId, tokensToRefresh)
            return null
        }

        val refreshedTokens = TokenPair(response.accessToken, response.refreshToken)

        val tokensSaved = tokenStore.saveSessionTokens(
            sessionId,
            tokensToRefresh,
            refreshedTokens
        )
        if (!tokensSaved) return null

        return BearerTokens(refreshedTokens.accessToken, refreshedTokens.refreshToken)
    }
}
