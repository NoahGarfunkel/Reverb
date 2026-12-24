package com.example.reverb.data.repository

import com.example.reverb.data.model.Profile
import com.example.reverb.data.model.UpdateProfileRequest
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.session.SessionScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@SingleIn(SessionScope::class)
@Inject
class ProfileRepository(
    private val client: HttpClient
) {
    private val _profile = MutableStateFlow<Profile?>(null)
    val profile = _profile.asStateFlow()

    suspend fun getCachedOrLoadProfile(): Profile =
        _profile.value ?: getAuthenticatedUserProfile()

    suspend fun getAuthenticatedUserProfile(): Profile {
        val profile = networkRequest {
            client.get("profiles/me").body<Profile>()
        }
        _profile.value = profile
        return profile
    }

    suspend fun updateAuthenticatedUserProfile(displayName: String, bio: String): Profile {
        val profile = networkRequest {
            client.put("profiles/me") {
                contentType(ContentType.Application.Json)
                setBody(UpdateProfileRequest(displayName, bio))
            }.body<Profile>()
        }
        _profile.value = profile
        return profile
    }
}
