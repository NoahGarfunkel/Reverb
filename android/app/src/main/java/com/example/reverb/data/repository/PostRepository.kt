package com.example.reverb.data.repository

import com.example.reverb.data.model.CreatePostRequest
import com.example.reverb.data.model.Post
import com.example.reverb.data.network.networkRequest
import com.example.reverb.data.session.SessionScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@SingleIn(SessionScope::class)
@Inject
class PostRepository(
    private val client: HttpClient
) {
    private val _feed = MutableStateFlow<List<Post>>(emptyList())
    val feed = _feed.asStateFlow()
    private val _profilePosts = MutableStateFlow<List<Post>>(emptyList())
    val profilePosts = _profilePosts.asStateFlow()

    suspend fun getPosts(username: String? = null): List<Post> =
        networkRequest {
            client.get("posts") {
                parameter("username", username)
            }.body()
        }

    suspend fun refreshProfilePosts() {
        _profilePosts.value = networkRequest {
            client.get("posts/me").body<List<Post>>()
        }
    }

    suspend fun refreshFeed() {
        _feed.value = getPosts()
    }

    suspend fun createPost(body: String): Post {
        val post = networkRequest {
            client.post("posts") {
                contentType(ContentType.Application.Json)
                setBody(CreatePostRequest(body))
            }.body<Post>()
        }
        _feed.update { posts ->
            (listOf(post) + posts).distinctBy { it.id }
        }
        _profilePosts.update { posts ->
            (listOf(post) + posts).distinctBy { it.id }
        }

        return post
    }
}