package com.example.reverb.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.network.SessionApiClientFactory
import com.example.reverb.data.repository.AuthRepository
import com.example.reverb.data.session.ActiveSession
import com.example.reverb.data.session.SessionGraph
import com.example.reverb.data.session.SessionGraphOwner
import com.example.reverb.data.storage.TokenStore
import com.example.reverb.testing.MainDispatcherExtension
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class SessionViewModelTest {
    @Test
    fun `session observes sign in and reports sign out failures`() = runTest {
        val activeSessionFlow = MutableStateFlow<ActiveSession?>(null)
        val activeSession = ActiveSession("session", mockk())
        val repository = mockk<AuthRepository>()
        val owner = mockk<SessionGraphOwner>()
        every { owner.activeSession } returns activeSessionFlow
        coEvery { repository.signOut() } throws DataAccessException()
        val viewModel = SessionViewModel(repository, owner)

        runCurrent()
        assertEquals(SessionState.SignedOut, viewModel.sessionState.value)

        activeSessionFlow.value = activeSession
        runCurrent()
        assertEquals(SessionState.SignedIn(activeSession), viewModel.sessionState.value)

        viewModel.signOut()
        runCurrent()
        assertEquals("We couldn’t sign you out. Please try again.", viewModel.uiState.value.signOutErrorMessage)
        assertEquals(SessionState.SignedIn(activeSession), viewModel.sessionState.value)

        viewModel.clearSignOutError()
        assertNull(viewModel.uiState.value.signOutErrorMessage)
    }

    @Test
    fun `sign out observes the cleared session`() = runTest {
        val activeSessionFlow = MutableStateFlow<ActiveSession?>(ActiveSession("session", mockk()))
        val repository = mockk<AuthRepository>()
        coEvery { repository.signOut() } coAnswers { activeSessionFlow.value = null }
        val owner = mockk<SessionGraphOwner>()
        every { owner.activeSession } returns activeSessionFlow
        val viewModel = SessionViewModel(repository, owner)
        runCurrent()

        viewModel.signOut()
        runCurrent()

        assertEquals(SessionState.SignedOut, viewModel.sessionState.value)
        assertNull(viewModel.uiState.value.signOutErrorMessage)
    }

    @Test
    fun `session reports an error when credentials cannot be read`() = runTest {
        val owner = mockk<SessionGraphOwner>()
        every { owner.activeSession } returns flow { throw DataAccessException() }
        val viewModel = SessionViewModel(mockk(), owner)

        assertEquals(SessionState.Loading, viewModel.sessionState.value)
        runCurrent()
        assertEquals(SessionState.Error, viewModel.sessionState.value)
    }

    @Test
    fun `graph survives UI collectors restarting until view model is cleared`() = runTest {
        val tokenStore = mockk<TokenStore>()
        every { tokenStore.storedSessionId } returns MutableStateFlow("session")
        val graph = mockk<SessionGraph>()
        every { graph.cancelAndCloseClient() } just runs
        val graphFactory = mockk<SessionGraph.Factory>()
        every { graphFactory.create(any()) } returns graph
        val clientFactory = mockk<SessionApiClientFactory>()
        every { clientFactory.create(any()) } returns mockk()
        val owner = SessionGraphOwner(tokenStore, graphFactory, clientFactory)
        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return SessionViewModel(mockk(), owner) as T
            }
        }
        val viewModel = ViewModelProvider.create(store, factory)[SessionViewModel::class]

        runCurrent()
        val firstCollector = backgroundScope.launch { viewModel.sessionState.collect {} }
        runCurrent()
        firstCollector.cancelAndJoin()
        val secondCollector = backgroundScope.launch { viewModel.sessionState.collect {} }
        runCurrent()

        assertEquals(SessionState.SignedIn(ActiveSession("session", graph)), viewModel.sessionState.value)
        verify(exactly = 1) { graphFactory.create(any()) }
        verify(exactly = 0) { graph.cancelAndCloseClient() }

        secondCollector.cancelAndJoin()
        store.clear()
        runCurrent()
        verify(exactly = 1) { graph.cancelAndCloseClient() }
    }
}
