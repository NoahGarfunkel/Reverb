package com.example.reverb.ui.auth.signin

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.data.InvalidCredentialsException
import com.example.reverb.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class SignInViewModelTest {
    @Test
    fun `invalid credentials show an error and successful retry clears it`() = runTest {
        val repository = mockk<AuthRepository>()
        coEvery { repository.login("sam", "wrong") } throws InvalidCredentialsException()
        coEvery { repository.login("sam", "right") } returns Unit
        val viewModel = SignInViewModel(repository)
        viewModel.username.setTextAndPlaceCursorAtEnd("sam")
        viewModel.password.setTextAndPlaceCursorAtEnd("wrong")

        viewModel.signIn()
        advanceUntilIdle()
        assertEquals(
            "Incorrect username or password. Please try again.",
            viewModel.uiState.value.errorMessage
        )
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.password.setTextAndPlaceCursorAtEnd("right")
        viewModel.signIn()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
        coVerify(exactly = 1) { repository.login("sam", "right") }
    }

    @Test
    fun `repeated sign in while loading submits credentials only once`() = runTest {
        val login = CompletableDeferred<Unit>()
        val repository = mockk<AuthRepository>()
        coEvery { repository.login("sam", "password") } coAnswers { login.await() }
        val viewModel = SignInViewModel(repository)
        viewModel.username.setTextAndPlaceCursorAtEnd("sam")
        viewModel.password.setTextAndPlaceCursorAtEnd("password")

        viewModel.signIn()
        runCurrent()
        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.signIn()
        runCurrent()
        coVerify(exactly = 1) { repository.login("sam", "password") }

        login.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
