package com.example.reverb.data.repository

import android.util.Log
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.model.AccessTokenResponse
import com.example.reverb.data.model.LoginRequest
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val client: HttpClient,
    private val tokenStore: TokenStore
) {
    suspend fun login(username: String, password: String) {
        val tokens = networkRequest {
            client.post("auth/login") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequest(username, password))
            }.body<AccessTokenResponse>()
        }

        try {
            tokenStore.save(tokens.accessToken, tokens.refreshToken)
        } catch (exception: IOException) {
            Log.w("AuthRepository", "Unable to save sign-in data.")
            throw DataAccessException(DataAccessFailure.General, exception)
        }
    }
}
