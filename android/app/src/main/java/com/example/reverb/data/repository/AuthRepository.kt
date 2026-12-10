package com.example.reverb.data.repository

import com.example.reverb.data.model.LoginRequest
import com.example.reverb.data.model.LoginResult
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val client: HttpClient
) {
    suspend fun login(username: String, password: String): LoginResult {
        val response = try {
            client.post("auth/login") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequest(username, password))
            }
        } catch (_: IOException) {
            return LoginResult.Failure
        }

        return when {
            response.status.isSuccess() -> LoginResult.Success
            response.status == HttpStatusCode.Unauthorized -> LoginResult.InvalidCredentials
            else -> LoginResult.Failure
        }
    }
}
