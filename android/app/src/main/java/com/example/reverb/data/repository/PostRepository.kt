package com.example.reverb.data.repository

import android.util.Log
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.CreatePostRequest
import com.example.reverb.data.model.Post
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import javax.inject.Inject
import kotlinx.io.IOException

class PostRepository @Inject constructor(
    private val client: HttpClient,
    private val tokenStore: TokenStore
) {
    suspend fun getPosts(username: String? = null): List<Post> =
        networkRequest {
            client.get("posts") {
                parameter("username", username)
            }.body()
        }

    suspend fun createPost(body: String): Post {
        val accessToken = try {
            tokenStore.getAccessToken()
        } catch (_: IOException) {
            Log.w("PostRepository", "Unable to read stored access token.")
            throw DataAccessException()
        }
        return networkRequest {
            client.post("posts") {
                bearerAuth(accessToken)
                contentType(ContentType.Application.Json)
                setBody(CreatePostRequest(body))
            }.body<Post>()
        }
    }
}