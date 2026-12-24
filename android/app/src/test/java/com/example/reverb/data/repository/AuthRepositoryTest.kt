package com.example.reverb.data.repository

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.InvalidCredentialsException
import com.example.reverb.data.InvalidRegistrationException
import com.example.reverb.data.RegistrationFailure
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.network.SessionApiClientFactory
import com.example.reverb.data.session.ActiveSession
import com.example.reverb.data.session.SessionGraph
import com.example.reverb.data.session.SessionGraphOwner
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthRepositoryTest {
    @Test
    fun `registration maps validation codes to failures`() = runTest {
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                assertEquals("/auth/register", request.url.encodedPath)
                respond(
                    """{"errors":{"DuplicateUserName":["Already taken"],"UnknownCode":["Invalid"]}}""",
                    HttpStatusCode.BadRequest,
                    headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        val tokenStore = mockk<TokenStore>()
        try {
            val failure = assertFailsWith<InvalidRegistrationException> {
                AuthRepository(client, tokenStore).register("sam", "password")
            }

            assertEquals(setOf(RegistrationFailure.UsernameTaken, RegistrationFailure.Other), failure.failures)
            coVerify(exactly = 0) { tokenStore.saveSessionCredentials(any(), any()) }
        } finally {
            client.close()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `cancellation during credential save leaves session determined by storage`() = runTest {
        val saveStarted = CompletableDeferred<Unit>()
        val tokenStore = mockk<TokenStore>()
        val storedSessionId = MutableStateFlow<String?>(null)
        every { tokenStore.storedSessionId } returns storedSessionId
        coEvery { tokenStore.saveSessionCredentials(any(), TokenPair("access", "refresh")) } coAnswers {
            saveStarted.complete(Unit)
            awaitCancellation()
        }
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val authenticationClient = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler {
                respond(
                    """{"tokenType":"Bearer","accessToken":"access","expiresIn":3600,"refreshToken":"refresh"}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        val repository = AuthRepository(authenticationClient, tokenStore)
        val sessions = mutableListOf<ActiveSession?>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            owner.activeSession.collect { sessions.add(it) }
        }

        try {
            val request = async { repository.login("sam", "password") }
            saveStarted.await()
            request.cancelAndJoin()
            assertTrue(request.isCancelled)
            assertNull(sessions.last())

            storedSessionId.value = "session"
            assertEquals("session", sessions.last()?.id)
        } finally {
            collector.cancelAndJoin()
            authenticationClient.close()
        }
    }

    @Test
    fun `canceled login allows a fresh registration`() = runTest {
        val firstStarted = CompletableDeferred<Unit>()
        val firstCanceled = CompletableDeferred<Unit>()
        var requests = 0
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                val requestNumber = ++requests
                assertEquals(
                    if (requestNumber == 1) "/auth/login" else "/auth/register",
                    request.url.encodedPath
                )
                if (requestNumber == 1) {
                    firstStarted.complete(Unit)
                    try {
                        awaitCancellation()
                    } finally {
                        firstCanceled.complete(Unit)
                    }
                }
                val access = if (requestNumber == 1) "old" else "new"
                respond(
                    """{"tokenType":"Bearer","accessToken":"$access","expiresIn":3600,"refreshToken":"refresh-$access"}""",
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json")
                )
            }
        }
        val authenticationClient = HttpClient(engine) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        val tokenStore = mockk<TokenStore>()
        val storedSessionId = MutableStateFlow<String?>(null)
        every { tokenStore.storedSessionId } returns storedSessionId
        coEvery { tokenStore.saveSessionCredentials(any(), TokenPair("new", "refresh-new")) } coAnswers {
            storedSessionId.value = firstArg()
        }
        coEvery { tokenStore.clearSessionCredentials() } coAnswers {
            storedSessionId.value = null
        }
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val repository = AuthRepository(authenticationClient, tokenStore)

        try {
            assertNull(owner.activeSession.first())
            val older = async { repository.login("old", "password") }
            firstStarted.await()
            older.cancelAndJoin()
            firstCanceled.await()
            repository.register("new", "password")
            assertFailsWith<CancellationException> { older.await() }

            assertEquals(true, owner.activeSession.first()?.id?.isNotEmpty())
            coVerify(exactly = 1) { tokenStore.saveSessionCredentials(any(), any()) }
            coVerify(exactly = 0) { tokenStore.saveSessionCredentials(any(), TokenPair("old", "refresh-old")) }
        } finally {
            repository.signOut()
            authenticationClient.close()
        }
    }

    @Test
    fun `failed login releases the request so a retry can sign in`() = runTest {
        var requests = 0
        val engine = MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler {
                requests++
                if (requests == 1) {
                    respond("", HttpStatusCode.Unauthorized)
                } else {
                    respond(
                        """{"tokenType":"Bearer","accessToken":"access","expiresIn":3600,"refreshToken":"refresh"}""",
                        HttpStatusCode.OK,
                        headersOf(HttpHeaders.ContentType, "application/json")
                    )
                }
            }
        }
        val authenticationClient = HttpClient(engine) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        val tokenStore = mockk<TokenStore>()
        val storedSessionId = MutableStateFlow<String?>(null)
        every { tokenStore.storedSessionId } returns storedSessionId
        coEvery { tokenStore.saveSessionCredentials(any(), TokenPair("access", "refresh")) } coAnswers {
            storedSessionId.value = firstArg()
        }
        coEvery { tokenStore.clearSessionCredentials() } coAnswers {
            storedSessionId.value = null
        }
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val repository = AuthRepository(authenticationClient, tokenStore)
        try {
            assertNull(owner.activeSession.first())
            assertFailsWith<InvalidCredentialsException> { repository.login("sam", "wrong") }
            repository.login("sam", "right")
            assertEquals(2, requests)
            coVerify(exactly = 1) { tokenStore.saveSessionCredentials(any(), any()) }
        } finally {
            repository.signOut()
            authenticationClient.close()
        }
    }

    @Test
    fun `sign out clears the current session`() = runTest {
        val tokenStore = mockk<TokenStore>()
        val storedSessionId = MutableStateFlow<String?>("session")
        every { tokenStore.storedSessionId } returns storedSessionId
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val repository = AuthRepository(mockk(), tokenStore)

        assertEquals("session", owner.activeSession.first()?.id)
        coEvery { tokenStore.clearSessionCredentials() } coAnswers {
            storedSessionId.value = null
        }
        repository.signOut()
        assertNull(owner.activeSession.first())
    }

    @Test
    fun `sign out reports credential storage errors`() = runTest {
        val tokenStore = mockk<TokenStore>()
        coEvery { tokenStore.clearSessionCredentials() } throws DataAccessException()
        val repository = AuthRepository(mockk(), tokenStore)

        assertFailsWith<DataAccessException> { repository.signOut() }
    }
}
