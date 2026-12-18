package com.example.reverb.data.repository

import com.example.reverb.data.model.AccessTokenResponse
import com.example.reverb.data.model.LoginRequest
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.plugins.auth.clearAuthTokens
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class AuthRepository @Inject constructor(
    private val client: HttpClient,
    private val tokenStore: TokenStore
) {
    val isSignedIn: Flow<Boolean> = tokenStore.hasAccessToken

    suspend fun login(username: String, password: String) {
        val tokens = networkRequest {
            client.post("auth/login") {
                attributes.put(AuthCircuitBreaker, Unit)
                contentType(ContentType.Application.Json)
                setBody(LoginRequest(username, password))
            }.body<AccessTokenResponse>()
        }

        tokenStore.save(tokens.accessToken, tokens.refreshToken)
        client.clearAuthTokens()
    }

    suspend fun signOut() {
        tokenStore.clear()
        client.clearAuthTokens()
    }
}
