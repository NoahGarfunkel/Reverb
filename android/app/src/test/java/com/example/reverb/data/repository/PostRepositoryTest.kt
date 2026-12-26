package com.example.reverb.data.repository

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.network.KtorBearerTokenRefresher
import com.example.reverb.data.network.SessionApiClientFactory
import com.example.reverb.data.storage.TokenStore
import com.example.reverb.testing.MainDispatcherExtension
import io.mockk.coEvery
import io.mockk.mockk
import io.ktor.client.HttpClient
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.io.IOException
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@ExtendWith(MainDispatcherExtension::class)
class PostRepositoryTest {
    private fun post(id: String, body: String = id) =
        """{"id":"$id","authorId":"author","username":"sam","createdAt":"2025-01-01T00:00:00Z","body":"$body","likes":0}"""

    @Test
    fun `newer feed refresh cancels older one without cancelling profile refresh`() = runTest {
        val feedStarted = CompletableDeferred<Unit>()
        val profileStarted = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var feedReads = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                val body = when {
                    request.url.encodedPath == "/posts/me" -> {
                        profileStarted.complete(Unit)
                        release.await()
                        "[${post("profile")}]"
                    }
                    ++feedReads == 1 -> {
                        feedStarted.complete(Unit)
                        withContext(NonCancellable) { release.await() }
                        "[${post("old")}]"
                    }
                    else -> "[${post("new")}]"
                }
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = PostRepository(client)
            val older = async { repository.refreshFeed() }
            val profile = async { repository.refreshProfilePosts() }
            feedStarted.await()
            profileStarted.await()
            repository.refreshFeed()
            release.complete(Unit)
            profile.await()
            older.join()
            assertTrue(older.isCancelled)
            assertEquals(listOf("new"), repository.feed.value.map { it.id })
            assertEquals(listOf("profile"), repository.profilePosts.value.map { it.id })
        } finally {
            client.close()
        }
    }

    @Test
    fun `creation cancels both refreshes and prepends confirmed post without duplicates`() = runTest {
        val feedStarted = CompletableDeferred<Unit>()
        val profileStarted = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var feedReads = 0
        var profileReads = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                val body = when {
                    request.method == HttpMethod.Post -> post("created")
                    request.url.encodedPath == "/posts/me" -> {
                        if (++profileReads == 1) "[${post("profile")},${post("created", "stale")}]"
                        else {
                            profileStarted.complete(Unit)
                            withContext(NonCancellable) { release.await() }
                            "[${post("old")}]"
                        }
                    }
                    else -> {
                        if (++feedReads == 1) "[${post("feed")}]"
                        else {
                            feedStarted.complete(Unit)
                            withContext(NonCancellable) { release.await() }
                            "[${post("old")}]"
                        }
                    }
                }
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = PostRepository(client)
            repository.refreshFeed()
            repository.refreshProfilePosts()
            val existingFeedPost = repository.feed.value.single()
            val existingProfilePost = repository.profilePosts.value.first()
            val feedRefresh = async { repository.refreshFeed() }
            val profileRefresh = async { repository.refreshProfilePosts() }
            feedStarted.await()
            profileStarted.await()
            val createdPost = repository.createPost("created")
            assertEquals(listOf(createdPost, existingFeedPost), repository.feed.value)
            assertEquals(listOf(createdPost, existingProfilePost), repository.profilePosts.value)
            release.complete(Unit)
            feedRefresh.join()
            profileRefresh.join()
            assertTrue(feedRefresh.isCancelled)
            assertTrue(profileRefresh.isCancelled)
            assertEquals(listOf(createdPost, existingFeedPost), repository.feed.value)
            assertEquals(listOf(createdPost, existingProfilePost), repository.profilePosts.value)
        } finally {
            client.close()
        }
    }

    @Test
    fun `newer profile posts refresh cancels older response`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var reads = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler {
                val body = if (++reads == 1) {
                    started.complete(Unit)
                    withContext(NonCancellable) { release.await() }
                    "[${post("old")}]"
                } else "[${post("new")}]"
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = PostRepository(client)
            val older = async { repository.refreshProfilePosts() }
            started.await()
            repository.refreshProfilePosts()
            release.complete(Unit)
            older.join()
            assertTrue(older.isCancelled)
            assertEquals(listOf("new"), repository.profilePosts.value.map { it.id })
        } finally {
            client.close()
        }
    }

    @Test
    fun `failed creation keeps active refresh running`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                if (request.method == HttpMethod.Post) {
                    respond("", HttpStatusCode.InternalServerError)
                } else {
                    started.complete(Unit)
                    release.await()
                    respond("[${post("server")}]", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = PostRepository(client)
            val refresh = async { repository.refreshFeed() }
            started.await()
            val exception = assertFailsWith<DataAccessException> { repository.createPost("failed") }
            assertEquals(DataAccessFailure.OutcomeUnknown, exception.failure)
            release.complete(Unit)
            refresh.await()
            assertEquals(listOf("server"), repository.feed.value.map { it.id })
        } finally {
            client.close()
        }
    }

    @Test
    fun `client request failure uses the shared general mapping`() = runTest {
        var requests = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler {
                requests++
                respond("", HttpStatusCode.BadRequest)
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val exception = assertFailsWith<DataAccessException> {
                PostRepository(client).createPost("hello")
            }
            assertEquals(DataAccessFailure.General, exception.failure)
            assertEquals(1, requests)
        } finally {
            client.close()
        }
    }

    @Test
    fun `feed read uses the shared connectivity mapping`() = runTest {
        val client = HttpClient(MockEngine { throw IOException("response lost") }) {
            defaultRequest { url("https://example.test/") }
        }
        try {
            val exception = assertFailsWith<DataAccessException> { PostRepository(client).getPosts() }
            assertEquals(DataAccessFailure.Connectivity, exception.failure)
        } finally {
            client.close()
        }
    }

    @Test
    fun `creation refreshes expired token and replays after unauthorized response`() = runTest {
        var tokens = TokenPair("old", "old-refresh")
        val tokenStore = mockk<TokenStore>()
        coEvery { tokenStore.getSessionTokens("A") } coAnswers { tokens }
        coEvery { tokenStore.saveSessionTokens("A", any(), any()) } coAnswers {
            val expected = secondArg<TokenPair>()
            if (tokens != expected) false else {
                tokens = thirdArg()
                true
            }
        }
        val authorizations = mutableListOf<String?>()
        var refreshes = 0
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                when (request.url.encodedPath) {
                    "/auth/refresh" -> {
                        refreshes++
                        respond(
                            """{"tokenType":"Bearer","accessToken":"new","expiresIn":3600,"refreshToken":"new-refresh"}""",
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ContentType, "application/json")
                        )
                    }
                    "/posts" -> {
                        val authorization = request.headers[HttpHeaders.Authorization]
                        authorizations += authorization
                        when (authorization) {
                            "Bearer old" -> respond("", HttpStatusCode.Unauthorized)
                            "Bearer new" ->
                                respond(post("created"), HttpStatusCode.Created, headersOf(HttpHeaders.ContentType, "application/json"))
                            else -> error("Unexpected authorization: $authorization")
                        }
                    }
                    else -> error("Unexpected path: ${request.url.encodedPath}")
                }
            }

        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine).create("A")
        try {
            val repository = PostRepository(client)
            val created = repository.createPost("hello")

            assertEquals("created", created.id)
            assertEquals(listOf<String?>("Bearer old", "Bearer new"), authorizations)
            assertEquals(1, refreshes)
            assertEquals(listOf(created), repository.feed.value)
        } finally {
            client.close()
        }
    }

    @Test
    fun `authenticated creation does not retry transport or conversion failures`() = runTest {
        for (responseLost in listOf(false, true)) {
            val tokenStore = mockk<TokenStore>()
            coEvery { tokenStore.getSessionTokens("A") } returns TokenPair("access", "refresh")
            var requests = 0
            val engine = MockEngine.config {
                dispatcher = StandardTestDispatcher(testScheduler)
                addHandler { request ->
                    requests++
                    assertEquals("/posts", request.url.encodedPath)
                    assertEquals("Bearer access", request.headers[HttpHeaders.Authorization])
                    if (responseLost) throw IOException("connection lost")
                    respond("invalid response", HttpStatusCode.Created, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            }
            val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine).create("A")
            try {
                val exception = assertFailsWith<DataAccessException> {
                    PostRepository(client).createPost("hello")
                }
                assertEquals(
                    if (responseLost) DataAccessFailure.Connectivity else DataAccessFailure.General,
                    exception.failure
                )
                assertEquals(1, requests)
            } finally {
                client.close()
            }
        }
    }
}
