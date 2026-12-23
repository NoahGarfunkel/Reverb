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
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType

@SingleIn(AppScope::class)
@Inject
class TokenRefresher(
    private val tokenStore: TokenStore
) {
    suspend fun refresh(params: RefreshTokensParams): BearerTokens? {
        val oldTokens = params.oldTokens ?: return null
        val refreshToken = oldTokens.refreshToken ?: return null
        val originalTokens = TokenPair(oldTokens.accessToken, refreshToken)

        // Ktor's cached tokens may differ from the credentials used by the failed request.
        if (params.response.call.request.headers[HttpHeaders.Authorization] != "Bearer ${originalTokens.accessToken}") {
            return null
        }
        if (tokenStore.getTokens() != originalTokens) return null

        val response = try {
            params.client.post("auth/refresh") {
                attributes.put(AuthCircuitBreaker, Unit)
                contentType(ContentType.Application.Json)
                setBody(RefreshTokenRequest(refreshToken))
            }.body<AccessTokenResponse>()
        } catch (exception: ClientRequestException) {
            if (exception.response.status != HttpStatusCode.Unauthorized) throw exception
            tokenStore.clearIfTokensMatch(originalTokens)
            return null
        }
        
        val newTokens = TokenPair(response.accessToken, response.refreshToken)

        val tokensSaved = tokenStore.saveIfTokensMatch(originalTokens, newTokens)
        if (!tokensSaved) return null

        return BearerTokens(newTokens.accessToken, newTokens.refreshToken)
    }
}
