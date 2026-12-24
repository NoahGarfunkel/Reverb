package com.example.reverb.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.TokenPair
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TokenStoreTest {
    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `session observation changes only when stored session identity changes`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val observed = mutableListOf<String?>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            tokenStore.storedSessionId.collect { observed.add(it) }
        }
        val initial = TokenPair("access", "refresh")
        val refreshed = TokenPair("new", "new-refresh")

        tokenStore.saveSessionCredentials("session", initial)
        assertTrue(tokenStore.saveSessionTokens("session", initial, refreshed))
        tokenStore.clearSessionCredentials()

        assertEquals(listOf(null, "session", null), observed)
        assertNull(tokenStore.getSessionTokens("session"))
        collector.cancelAndJoin()
    }

    @Test
    fun `old session cannot overwrite or clear a new session even with identical tokens`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val tokens = TokenPair("access", "refresh")
        val first = "first"
        tokenStore.saveSessionCredentials(first, tokens)

        tokenStore.clearSessionCredentials()
        assertNull(tokenStore.storedSessionId.first())
        assertNull(tokenStore.getSessionTokens(first))

        val second = "second"
        tokenStore.saveSessionCredentials(second, tokens)
        assertEquals(second, tokenStore.storedSessionId.first())
        assertNull(tokenStore.getSessionTokens(first))
        assertFalse(tokenStore.saveSessionTokens(first, tokens, TokenPair("old", "old")))
        tokenStore.clearSessionCredentials(first, tokens)
        assertEquals(second, tokenStore.storedSessionId.first())
        assertEquals(tokens, tokenStore.getSessionTokens(second))
    }

    @Test
    fun `stale refresh cannot overwrite newer tokens in the same session`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val old = TokenPair("old", "old-refresh")
        val updated = TokenPair("new", "new-refresh")
        tokenStore.saveSessionCredentials("session", old)
        assertTrue(tokenStore.saveSessionTokens("session", old, updated))

        assertFalse(tokenStore.saveSessionTokens("session", old, TokenPair("stale", "stale-refresh")))
        assertEquals("session", tokenStore.storedSessionId.first())
        assertEquals(updated, tokenStore.getSessionTokens("session"))
    }

    @Test
    fun `rejected refresh preserves newer tokens in the same session`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val old = TokenPair("old", "old-refresh")
        val updated = TokenPair("new", "new-refresh")
        val id = "session"
        tokenStore.saveSessionCredentials(id, old)

        assertTrue(tokenStore.saveSessionTokens(id, old, updated))
        assertEquals(id, tokenStore.storedSessionId.first())
        assertEquals(updated, tokenStore.getSessionTokens(id))
        tokenStore.clearSessionCredentials(id, old)
        assertEquals(id, tokenStore.storedSessionId.first())
        assertEquals(updated, tokenStore.getSessionTokens(id))
    }

    @Test
    fun `rejected refresh clears matching session and tokens`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val tokens = TokenPair("access", "refresh")
        tokenStore.saveSessionCredentials("session", tokens)

        tokenStore.clearSessionCredentials("session", tokens)

        assertNull(tokenStore.storedSessionId.first())
        assertNull(tokenStore.getSessionTokens("session"))
    }

    @Test
    fun `incomplete session tokens are reported without altering them`() = runTest {
        val preferences = mutablePreferencesOf(
            stringPreferencesKey("session_id") to "session",
            stringPreferencesKey("access_token") to "access"
        )
        val original = preferences.toPreferences()
        val dataStore = InMemoryPreferences(preferences)
        val tokenStore = TokenStore(dataStore)

        assertFailsWith<DataAccessException> { tokenStore.getSessionTokens("session") }
        assertEquals(original, dataStore.data.value)
    }

    private class InMemoryPreferences(initial: Preferences = emptyPreferences()) : DataStore<Preferences> {
        private val mutex = Mutex()
        private val state = MutableStateFlow(initial)
        override val data = state.asStateFlow()

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            mutex.withLock {
                transform(state.value).also { state.value = it }
            }
    }
}
