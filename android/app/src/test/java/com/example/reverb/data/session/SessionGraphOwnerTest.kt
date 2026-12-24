package com.example.reverb.data.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.network.SessionApiClientFactory
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SessionGraphOwnerTest {
    private val tokens = TokenPair("access", "refresh")

    @Test
    fun `credential writes drive sign in and sign out`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val sessions = mutableListOf<ActiveSession?>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            owner.activeSession.collect { sessions.add(it) }
        }

        assertNull(sessions.last())
        tokenStore.saveSessionCredentials("session", tokens)
        val sessionId = sessions.last()!!.id
        assertEquals(sessionId, tokenStore.storedSessionId.first())
        val refreshed = TokenPair("new", "new-refresh")
        assertTrue(tokenStore.saveSessionTokens(sessionId, tokens, refreshed))
        verify(exactly = 1) { sessionGraphFactory.create(any()) }

        tokenStore.clearSessionCredentials()
        assertNull(sessions.last())
        assertNull(tokenStore.storedSessionId.first())
        verify(exactly = 1) { graph.cancelAndCloseClient() }
        collector.cancelAndJoin()
    }

    @Test
    fun `persisted session transitions create and retire graphs`() = runTest {
        val storedSessionId = MutableStateFlow<String?>(null)
        val tokenStore = mockk<TokenStore>()
        every { tokenStore.storedSessionId } returns storedSessionId
        val firstGraph = mockk<SessionGraph>()
        val secondGraph = mockk<SessionGraph>()
        every { firstGraph.cancelAndCloseClient() } just runs
        every { secondGraph.cancelAndCloseClient() } just runs
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } returnsMany listOf(firstGraph, secondGraph)
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val sessions = mutableListOf<ActiveSession?>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            owner.activeSession.collect { sessions.add(it) }
        }

        assertNull(sessions.last())
        storedSessionId.value = "first"
        assertEquals("first", sessions.last()?.id)
        storedSessionId.value = "second"
        assertEquals("second", sessions.last()?.id)
        verify(exactly = 1) { firstGraph.cancelAndCloseClient() }
        storedSessionId.value = null
        assertNull(sessions.last())
        verify(exactly = 1) { secondGraph.cancelAndCloseClient() }
        collector.cancelAndJoin()
    }

    @Test
    fun `stopping session observation retires its graph`() = runTest {
        val tokenStore = mockk<TokenStore>()
        every { tokenStore.storedSessionId } returns MutableStateFlow("session")
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            owner.activeSession.collect {}
        }

        verify(exactly = 0) { graph.cancelAndCloseClient() }
        collector.cancelAndJoin()
        verify(exactly = 1) { graph.cancelAndCloseClient() }
    }

    @Test
    fun `graph creation failure cancels and closes client`() = runTest {
        val tokenStore = mockk<TokenStore>()
        every { tokenStore.storedSessionId } returns MutableStateFlow("session")
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } throws IllegalStateException("creation failed")
        val clientJob = Job()
        val client = mockk<HttpClient>()
        every { client.coroutineContext } returns clientJob
        every { client.close() } just runs
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create(any()) } returns client
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)

        assertFailsWith<IllegalStateException> { owner.activeSession.first() }
        assertTrue(clientJob.isCancelled)
        verify(exactly = 1) { client.close() }
    }

    @Test
    fun `clearing rejected credentials retires session graph`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        tokenStore.saveSessionCredentials("session", tokens)
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        val sessionGraphFactory = mockk<SessionGraph.Factory>()
        every { sessionGraphFactory.create(any()) } returns graph
        val sessionClientFactory = mockk<SessionApiClientFactory>()
        every { sessionClientFactory.create("session") } returns mockk()
        val owner = SessionGraphOwner(tokenStore, sessionGraphFactory, sessionClientFactory)
        val sessions = mutableListOf<ActiveSession?>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            owner.activeSession.collect { sessions.add(it) }
        }

        tokenStore.clearSessionCredentials("session", tokens)

        assertNull(sessions.last())
        assertNull(tokenStore.storedSessionId.first())
        assertNull(tokenStore.getSessionTokens("session"))
        verify(exactly = 1) { graph.cancelAndCloseClient() }
        collector.cancelAndJoin()
    }

    private class InMemoryPreferences : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())
        override val data = state.asStateFlow()

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }
}
