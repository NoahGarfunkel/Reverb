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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PostRepository @Inject constructor(
    private val client: HttpClient,
    private val tokenStore: TokenStore
) {
    private val _feed = MutableStateFlow<List<Post>>(emptyList())
    val feed = _feed.asStateFlow()

    suspend fun getPosts(username: String? = null): List<Post> =
        networkRequest {
            client.get("posts") {
                parameter("username", username)
            }.body()
        }

    suspend fun refreshFeed() {
        _feed.value = getPosts()
    }

    suspend fun createPost(body: String): Post {
        val accessToken = try {
            tokenStore.getAccessToken()
        } catch (_: IOException) {
            Log.w("PostRepository", "Unable to read stored access token.")
            throw DataAccessException()
        }

        val post = networkRequest {
            client.post("posts") {
                bearerAuth(accessToken)
                contentType(ContentType.Application.Json)
                setBody(CreatePostRequest(body))
            }.body<Post>()
        }
        
        _feed.update { posts -> listOf(post) + posts }

        return post
    }
}