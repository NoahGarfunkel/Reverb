package com.example.reverb.data.repository

import com.example.reverb.data.InvalidCredentialsException
import com.example.reverb.data.InvalidRegistrationException
import com.example.reverb.data.RegistrationFailure
import com.example.reverb.data.model.AccessTokenResponse
import com.example.reverb.data.model.LoginRequest
import com.example.reverb.data.model.RegistrationRequest
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.model.ValidationProblem
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.storage.TokenStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlin.uuid.Uuid

@SingleIn(AppScope::class)
@Inject
class AuthRepository(
    private val authenticationClient: HttpClient,
    private val tokenStore: TokenStore
) {
    suspend fun register(username: String, password: String) {
        val tokens = networkRequest {
            try {
                authenticationClient.post("auth/register") {
                    contentType(ContentType.Application.Json)
                    setBody(RegistrationRequest(username, password))
                }.body<AccessTokenResponse>()
            } catch (exception: ClientRequestException) {
                if (exception.response.status != HttpStatusCode.BadRequest) throw exception

                val problem = exception.response.body<ValidationProblem>()
                if (problem.errors.isEmpty()) throw exception

                val failures = problem.errors.keys.map { code ->
                    if (code == "DuplicateUserName") {
                        RegistrationFailure.UsernameTaken
                    } else {
                        RegistrationFailure.Other
                    }
                }.toSet()

                throw InvalidRegistrationException(failures)
            }
        }
        saveSessionCredentials(tokens)
    }

    suspend fun login(username: String, password: String) {
        val tokens = networkRequest {
            try {
                authenticationClient.post("auth/login") {
                    contentType(ContentType.Application.Json)
                    setBody(LoginRequest(username, password))
                }.body<AccessTokenResponse>()
            } catch (exception: ClientRequestException) {
                if (exception.response.status == HttpStatusCode.Unauthorized) {
                    throw InvalidCredentialsException()
                }
                throw exception
            }
        }
        saveSessionCredentials(tokens)
    }

    suspend fun signOut() {
        tokenStore.clearSessionCredentials()
    }

    private suspend fun saveSessionCredentials(tokens: AccessTokenResponse) {

        val sessionId = Uuid.random().toString()
        tokenStore.saveSessionCredentials(sessionId, TokenPair(tokens.accessToken, tokens.refreshToken))
    }
}
