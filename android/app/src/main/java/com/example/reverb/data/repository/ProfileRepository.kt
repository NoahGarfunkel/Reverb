package com.example.reverb.data.repository

import com.example.reverb.data.model.Profile
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val client: HttpClient,
    private val tokenStore: TokenStore
) {
    suspend fun getAuthenticatedUserProfile(): Profile {
        val accessToken = tokenStore.getAccessToken()
        return networkRequest {
            client.get("profiles/me") {
                bearerAuth(accessToken)
            }.body()
        }
    }
}
