package com.example.reverb.data.network

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.emptyPreferences
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.session.SessionGraph
import com.example.reverb.data.session.SessionGraphOwner
import com.example.reverb.data.session.SessionViewModelFactory
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import okio.BufferedSink
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import okio.buffer
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SessionApiClientFactoryTest {
    @TempDir
    lateinit var temporaryDirectory: File

    @Test
    fun `refresh rejection transform continues after session client is retired`() = runTest {
        val clearStarted = CompletableDeferred<Unit>()
        val releaseClear = CompletableDeferred<Unit>()
        val file = File(temporaryDirectory, "tokens.preferences_pb")
        val dataStore = preferencesDataStore(file)
        val tokenStore = TokenStore(object : DataStore<Preferences> by dataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
                dataStore.updateData { preferences ->
                    val updated = transform(preferences)
                    if (updated.asMap().isEmpty()) {
                        clearStarted.complete(Unit)
                        releaseClear.await()
                    }
                    updated
                }
        })
        tokenStore.saveSessionCredentials("A", TokenPair("access", "refresh"))
        val clientFactory = rejectingClientFactory(tokenStore)
        val graphCreated = CompletableDeferred<SessionGraph>()
        val graphFactory = mockk<SessionGraph.Factory>()
        every { graphFactory.create(any()) } answers {
            graphWithClient(firstArg()).also { graphCreated.complete(it) }
        }
        val collector = backgroundScope.launch {
            SessionGraphOwner(tokenStore, graphFactory, clientFactory).activeSession.collect {}
        }
        val graph = graphCreated.await()
        val request = backgroundScope.async { runCatching { graph.client.get("posts") } }
        clearStarted.await()

        collector.cancelAndJoin()
        assertTrue(graph.client.coroutineContext[Job]!!.isCancelled)
        assertTrue(request.isActive)
        assertTrue(readPersistedPreferences(file).asMap().isNotEmpty())

        releaseClear.complete(Unit)
        assertTrue(request.await().isFailure)
        // Wait for the serialized writer, not just its cache publication, before reading disk.
        dataStore.updateData { it }
        assertNull(tokenStore.storedSessionId.first())
        assertTrue(readPersistedPreferences(file).asMap().isEmpty())
    }

    @Test
    fun `refresh rejection already writing commits after session client is retired`() = runTest {
        val writeStarted = CompletableDeferred<Unit>()
        val releaseWrite = CompletableDeferred<Unit>()
        val file = File(temporaryDirectory, "tokens.preferences_pb")
        val serializer = object : OkioSerializer<Preferences> by PreferencesSerializer {
            override suspend fun writeTo(t: Preferences, sink: BufferedSink) {
                if (t.asMap().isEmpty()) {
                    writeStarted.complete(Unit)
                    releaseWrite.await()
                }
                PreferencesSerializer.writeTo(t, sink)
            }
        }
        val dataStore = preferencesDataStore(file, serializer)
        val tokenStore = TokenStore(dataStore)
        tokenStore.saveSessionCredentials("A", TokenPair("access", "refresh"))
        val graphCreated = CompletableDeferred<SessionGraph>()
        val graphFactory = mockk<SessionGraph.Factory>()
        every { graphFactory.create(any()) } answers {
            graphWithClient(firstArg()).also { graphCreated.complete(it) }
        }
        val collector = backgroundScope.launch {
            SessionGraphOwner(tokenStore, graphFactory, rejectingClientFactory(tokenStore))
                .activeSession.collect {}
        }
        val graph = graphCreated.await()
        val request = backgroundScope.async { runCatching { graph.client.get("posts") } }
        writeStarted.await()

        collector.cancelAndJoin()
        assertTrue(graph.client.coroutineContext[Job]!!.isCancelled)
        request.cancelAndJoin()
        assertFailsWith<CancellationException> { request.await() }
        assertTrue(readPersistedPreferences(file).asMap().isNotEmpty())
        releaseWrite.complete(Unit)

        dataStore.updateData { it }
        assertNull(tokenStore.storedSessionId.first())
        assertTrue(readPersistedPreferences(file).asMap().isEmpty())
    }

    @Test
    fun `session guard protects replacement from refresh cleanup resumed after old client retirement`() = runTest {
        val clearStarted = CompletableDeferred<Unit>()
        val releaseClear = CompletableDeferred<Unit>()
        val clearTransformed = CompletableDeferred<Unit>()
        val file = File(temporaryDirectory, "tokens.preferences_pb")
        val dataStore = preferencesDataStore(file)
        var pauseClear = false
        val tokenStore = TokenStore(object : DataStore<Preferences> by dataStore {
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                if (pauseClear) {
                    clearStarted.complete(Unit)
                    releaseClear.await()
                }
                return dataStore.updateData { preferences ->
                    transform(preferences).also {
                        if (pauseClear) {
                            assertEquals(preferences, it)
                            clearTransformed.complete(Unit)
                        }
                    }
                }
            }
        })
        tokenStore.saveSessionCredentials("A", TokenPair("access", "refresh"))
        pauseClear = true
        val graphCreated = CompletableDeferred<SessionGraph>()
        val replacementCreated = CompletableDeferred<Unit>()
        val graphFactory = mockk<SessionGraph.Factory>()
        every { graphFactory.create(any()) } answers {
            graphWithClient(firstArg()).also { graphCreated.complete(it) }
        }
        val collector = backgroundScope.launch {
            SessionGraphOwner(tokenStore, graphFactory, rejectingClientFactory(tokenStore))
                .activeSession.collect { if (it?.id == "B") replacementCreated.complete(Unit) }
        }
        val graph = graphCreated.await()
        val request = backgroundScope.async { runCatching { graph.client.get("posts") } }
        clearStarted.await()

        val replacementTokens = TokenPair("B-access", "B-refresh")
        TokenStore(dataStore).saveSessionCredentials("B", replacementTokens)
        replacementCreated.await()
        assertTrue(graph.client.coroutineContext[Job]!!.isCancelled)
        assertTrue(request.isActive)
        releaseClear.complete(Unit)

        clearTransformed.await()
        assertTrue(request.await().isFailure)
        assertEquals("B", tokenStore.storedSessionId.first())
        assertEquals(replacementTokens, tokenStore.getSessionTokens("B"))
        dataStore.updateData { it }
        assertEquals(dataStore.data.first(), readPersistedPreferences(file))
        collector.cancelAndJoin()
    }

    private fun TestScope.preferencesDataStore(
        file: File,
        serializer: OkioSerializer<Preferences> = PreferencesSerializer
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        // Real DataStore transactions with a file backend that supports replacement on Windows.
        storage = OkioStorage(FileSystem.SYSTEM, serializer) { file.toOkioPath() },
        scope = backgroundScope
    )

    private suspend fun readPersistedPreferences(file: File): Preferences =
        FileSystem.SYSTEM.source(file.toOkioPath()).buffer().use { PreferencesSerializer.readFrom(it) }

    private fun TestScope.rejectingClientFactory(tokenStore: TokenStore): SessionApiClientFactory {
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { respond("", HttpStatusCode.Unauthorized) }
        }
        return SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine)
    }

    private fun graphWithClient(httpClient: HttpClient) = object : SessionGraph {
        override val client = httpClient
        override val sessionViewModelFactory: SessionViewModelFactory
            get() = error("Not used by client lifetime tests")
    }

    @Test
    fun `API unauthorized response without stored tokens does not attempt refresh`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        var requests = 0
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                requests++
                assertTrue(request.url.encodedPath.endsWith("/posts"))
                assertNull(request.headers[HttpHeaders.Authorization])
                respond("", HttpStatusCode.Unauthorized)
            }
        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine).create("A")
        try {
            val failure = assertFailsWith<ClientRequestException> { client.get("posts") }

            assertEquals(HttpStatusCode.Unauthorized, failure.response.status)
            assertEquals(1, requests)
            assertNull(tokenStore.storedSessionId.first())
        } finally {
            client.close()
        }
    }

    @Test
    fun `late unauthorized response retries with already refreshed session tokens`() = runTest {
        var tokens = TokenPair("old", "old-refresh")
        val slowStarted = CompletableDeferred<Unit>()
        val releaseSlow = CompletableDeferred<Unit>()
        var refreshCount = 0
        val tokenStore = mockk<TokenStore>()
        coEvery { tokenStore.getSessionTokens("A") } coAnswers { tokens }
        coEvery { tokenStore.saveSessionTokens("A", any(), any()) } coAnswers {
            val expected = secondArg<TokenPair>()
            if (tokens != expected) false else {
                tokens = thirdArg()
                true
            }
        }
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                when {
                    request.url.encodedPath.endsWith("/auth/refresh") -> {
                        refreshCount++
                        respond(
                            """{"tokenType":"Bearer","accessToken":"new","expiresIn":3600,"refreshToken":"new-refresh"}""",
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ContentType, "application/json")
                        )
                    }
                    request.headers[HttpHeaders.Authorization] == "Bearer old" -> {
                        if (request.url.encodedPath.endsWith("/slow")) {
                            slowStarted.complete(Unit)
                            releaseSlow.await()
                        }
                        respond("", HttpStatusCode.Unauthorized)
                    }
                    else -> {
                        assertEquals("Bearer new", request.headers[HttpHeaders.Authorization])
                        respond("ok", HttpStatusCode.OK)
                    }
                }
            }
        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine)
            .create("A")
        try {
            val slow = async { client.get("slow") }
            slowStarted.await()
            assertEquals(HttpStatusCode.OK, client.get("fast").status)
            releaseSlow.complete(Unit)
            assertEquals(HttpStatusCode.OK, slow.await().status)
            assertEquals(1, refreshCount)
        } finally {
            client.close()
        }
    }

    @Test
    fun `unauthorized response from another origin never receives session credentials`() = runTest {
        val tokenStore = mockk<TokenStore>()
        coEvery { tokenStore.getSessionTokens("A") } returns TokenPair("access", "refresh")
        val authorizations = mutableListOf<String?>()
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                authorizations += request.headers[HttpHeaders.Authorization]
                respond("", HttpStatusCode.Unauthorized)
            }
        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine)
            .create("A")
        try {
            assertTrue(runCatching { client.get("https://other.example/posts") }.isFailure)
            assertEquals(listOf<String?>(null), authorizations)
        } finally {
            client.close()
        }
    }

    @Test
    fun `late refresh cannot save credentials into a replacement session`() = runTest {
        val tokens = TokenPair("access", "refresh")
        var currentSession = "A"
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val tokenStore = mockk<TokenStore>()
        coEvery { tokenStore.getSessionTokens(any()) } coAnswers {
            if (firstArg<String>() == currentSession) tokens else null
        }
        coEvery { tokenStore.saveSessionTokens(any(), any(), any()) } coAnswers {
            firstArg<String>() == currentSession
        }
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                if (request.url.encodedPath.endsWith("/auth/refresh")) {
                    started.complete(Unit)
                    release.await()
                    respond(
                        """{"tokenType":"Bearer","accessToken":"new","expiresIn":3600,"refreshToken":"new-refresh"}""",
                        HttpStatusCode.OK,
                        headersOf(HttpHeaders.ContentType, "application/json")
                    )
                } else {
                    respond("", HttpStatusCode.Unauthorized)
                }
            }
        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine)
            .create("A")
        try {
            val request = async { runCatching { client.get("posts") } }
            started.await()
            currentSession = "B"
            release.complete(Unit)

            assertTrue(request.await().isFailure)
            coVerify(exactly = 1) {
                tokenStore.saveSessionTokens("A", tokens, TokenPair("new", "new-refresh"))
            }
            coVerify(exactly = 0) { tokenStore.clearSessionCredentials(any(), any()) }
            assertEquals(tokens, tokenStore.getSessionTokens("B"))
        } finally {
            client.close()
        }
    }

    @Test
    fun `retiring client cancels an active request`() = runTest {
        val started = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val tokenStore = mockk<TokenStore>()
        coEvery { tokenStore.getSessionTokens("A") } returns TokenPair("access", "refresh")
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled.complete(Unit)
                }
            }
        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine)
            .create("A")
        val request = backgroundScope.async { client.get("posts") }
        started.await()
        client.coroutineContext.cancel()
        client.close()
        cancelled.await()
        assertFailsWith<CancellationException> { request.await() }
    }

    @Test
    fun `refresh rejection clears matching session credentials`() = runTest {
        verifyRefreshRejection()
    }

    @Test
    fun `late refresh rejection leaves replacement session credentials intact`() = runTest {
        verifyRefreshRejection("B", TokenPair("access", "refresh"))
    }

    @Test
    fun `late refresh rejection leaves newer tokens in the same session intact`() = runTest {
        verifyRefreshRejection("A", TokenPair("new", "new-refresh"))
    }

    private suspend fun TestScope.verifyRefreshRejection(
        replacementSessionId: String? = null,
        replacementTokens: TokenPair = TokenPair("access", "refresh")
    ) {
        val tokenStore = TokenStore(InMemoryPreferences())
        tokenStore.saveSessionCredentials("A", TokenPair("access", "refresh"))
        val refreshStarted = CompletableDeferred<Unit>()
        val releaseRefresh = CompletableDeferred<Unit>()
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                if (request.url.encodedPath.endsWith("/auth/refresh")) {
                    refreshStarted.complete(Unit)
                    releaseRefresh.await()
                }
                respond("", HttpStatusCode.Unauthorized)
            }
        }
        val client = SessionApiClientFactory(tokenStore, KtorBearerTokenRefresher(tokenStore), engine).create("A")
        try {
            val request = backgroundScope.async { runCatching { client.get("posts") } }
            refreshStarted.await()
            if (replacementSessionId == "A") {
                assertTrue(
                    tokenStore.saveSessionTokens(
                        "A", TokenPair("access", "refresh"), replacementTokens
                    )
                )
            } else if (replacementSessionId != null) {
                tokenStore.saveSessionCredentials(replacementSessionId, replacementTokens)
            }
            releaseRefresh.complete(Unit)
            assertTrue(request.await().isFailure)
            assertEquals(replacementSessionId, tokenStore.storedSessionId.first())
            if (replacementSessionId == null) {
                assertNull(tokenStore.getSessionTokens("A"))
            } else {
                assertEquals(replacementTokens, tokenStore.getSessionTokens(replacementSessionId))
            }
        } finally {
            client.close()
        }
    }

    private class InMemoryPreferences : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())
        override val data = state.asStateFlow()

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }
}
