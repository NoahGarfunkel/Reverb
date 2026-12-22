package com.example.reverb.ui

import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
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
        val signedIn = MutableStateFlow(false)
        val repository = mockk<AuthRepository>()
        every { repository.isSignedIn } returns signedIn
        coEvery { repository.signOut() } throws DataAccessException()
        val viewModel = SessionViewModel(repository)

        runCurrent()
        assertEquals(SessionStatus.SignedOut, viewModel.uiState.value.sessionStatus)

        signedIn.value = true
        runCurrent()
        assertEquals(SessionStatus.SignedIn, viewModel.uiState.value.sessionStatus)

        viewModel.signOut()
        runCurrent()
        assertEquals("We couldn’t sign you out. Please try again.", viewModel.uiState.value.errorMessage)
        assertEquals(SessionStatus.SignedIn, viewModel.uiState.value.sessionStatus)

        viewModel.clearError()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `session reports an error when credentials cannot be read`() = runTest {
        val repository = mockk<AuthRepository>()
        every { repository.isSignedIn } returns flow { throw DataAccessException() }
        val viewModel = SessionViewModel(repository)

        assertEquals(SessionStatus.Loading, viewModel.uiState.value.sessionStatus)
        runCurrent()
        assertEquals(SessionStatus.Error, viewModel.uiState.value.sessionStatus)
    }
}
