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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

@SingleIn(SessionScope::class)
@Inject
class PostRepository(
    private val client: HttpClient
) {
    private var feedRefresh: Job? = null
    private var profilePostsRefresh: Job? = null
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

    suspend fun refreshProfilePosts() = withContext(Dispatchers.Main.immediate) {
        profilePostsRefresh?.cancel()
        val job = currentCoroutineContext().job
        profilePostsRefresh = job
        try {
            val posts = networkRequest { client.get("posts/me").body<List<Post>>() }
            ensureActive()
            _profilePosts.value = posts
        } finally {
            if (profilePostsRefresh === job) profilePostsRefresh = null
        }
    }

    suspend fun refreshFeed() = withContext(Dispatchers.Main.immediate) {
        feedRefresh?.cancel()
        val job = currentCoroutineContext().job
        feedRefresh = job
        try {
            val posts = getPosts()
            ensureActive()
            _feed.value = posts
        } finally {
            if (feedRefresh === job) feedRefresh = null
        }
    }

    suspend fun createPost(body: String): Post = withContext(Dispatchers.Main.immediate) {
        val post = networkRequest {
            client.post("posts") {
                contentType(ContentType.Application.Json)
                setBody(CreatePostRequest(body))
            }.body<Post>()
        }
        feedRefresh?.cancel()
        profilePostsRefresh?.cancel()
        _feed.update { posts -> (listOf(post) + posts).distinctBy { it.id } }
        _profilePosts.update { posts -> (listOf(post) + posts).distinctBy { it.id } }
        post
    }
}