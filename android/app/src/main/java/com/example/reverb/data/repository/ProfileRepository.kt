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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

@SingleIn(SessionScope::class)
@Inject
class ProfileRepository(
    private val client: HttpClient
) {
    private var profileRefresh: Job? = null
    private val _profile = MutableStateFlow<Profile?>(null)
    val profile = _profile.asStateFlow()

    suspend fun getCachedOrLoadProfile(): Profile =
        _profile.value ?: refreshAuthenticatedUserProfile()

    suspend fun refreshAuthenticatedUserProfile(): Profile = withContext(Dispatchers.Main.immediate) {
        profileRefresh?.cancel()
        val job = currentCoroutineContext().job
        profileRefresh = job
        try {
            val fetchedProfile = networkRequest { client.get("profiles/me").body<Profile>() }
            ensureActive()
            _profile.value = fetchedProfile
            fetchedProfile
        } finally {
            if (profileRefresh === job) profileRefresh = null
        }
    }

    suspend fun updateAuthenticatedUserProfile(displayName: String, bio: String): Profile =
        withContext(Dispatchers.Main.immediate) {
            val profile = networkRequest {
                client.put("profiles/me") {
                    contentType(ContentType.Application.Json)
                    setBody(UpdateProfileRequest(displayName, bio))
                }.body<Profile>()
            }
            profileRefresh?.cancel()
            profileRefresh = null
            _profile.value = profile
            profile
        }
}
