package com.example.reverb.data.repository

import com.example.reverb.data.model.Profile
import com.example.reverb.data.model.UpdateProfileRequest
import com.example.reverb.data.network.networkRequest
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val client: HttpClient
) {
    suspend fun getAuthenticatedUserProfile(): Profile =
        networkRequest {
            client.get("profiles/me").body()
        }

    suspend fun updateAuthenticatedUserProfile(displayName: String, bio: String): Profile =
        networkRequest {
            client.put("profiles/me") {
                contentType(ContentType.Application.Json)
                setBody(UpdateProfileRequest(displayName, bio))
            }.body()
        }
}
