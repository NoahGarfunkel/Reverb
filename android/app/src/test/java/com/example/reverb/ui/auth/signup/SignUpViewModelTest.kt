package com.example.reverb.ui.auth.signup

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.data.InvalidRegistrationException
import com.example.reverb.data.RegistrationFailure
import com.example.reverb.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class SignUpViewModelTest {
    @Test
    fun `invalid username and mismatched passwords prevent registration`() = runTest {
        val repository = mockk<AuthRepository>()
        val viewModel = SignUpViewModel(repository, SavedStateHandle())
        runCurrent()
        viewModel.username.setTextAndPlaceCursorAtEnd("bad username")
        viewModel.password.setTextAndPlaceCursorAtEnd("password")
        viewModel.passwordConfirmation.setTextAndPlaceCursorAtEnd("different")

        viewModel.signUp()
        runCurrent()

        assertEquals(
            "Use letters, numbers, or - . _ @ + only.",
            viewModel.uiState.value.usernameErrorMessage
        )
        assertEquals("Passwords don’t match.", viewModel.uiState.value.passwordConfirmationErrorMessage)
        coVerify(exactly = 0) { repository.register(any(), any()) }
    }

    @Test
    fun `empty fields show required errors without registration`() = runTest {
        val repository = mockk<AuthRepository>()
        val viewModel = SignUpViewModel(repository, SavedStateHandle())
        runCurrent()

        viewModel.signUp()
        runCurrent()

        assertEquals("Enter a username.", viewModel.uiState.value.usernameErrorMessage)
        assertEquals("Enter a password.", viewModel.uiState.value.passwordErrorMessage)
        assertEquals("Confirm your password.", viewModel.uiState.value.passwordConfirmationErrorMessage)
        coVerify(exactly = 0) { repository.register(any(), any()) }
    }

    @Test
    fun `valid sign up submits entered credentials`() = runTest {
        val repository = mockk<AuthRepository>()
        coEvery { repository.register("sam", "password") } returns Unit
        val viewModel = SignUpViewModel(repository, SavedStateHandle())
        runCurrent()
        viewModel.username.setTextAndPlaceCursorAtEnd("sam")
        viewModel.password.setTextAndPlaceCursorAtEnd("password")
        viewModel.passwordConfirmation.setTextAndPlaceCursorAtEnd("password")

        viewModel.signUp()
        runCurrent()

        coVerify(exactly = 1) { repository.register("sam", "password") }
        assertNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `username accepts 256 characters and rejects 257`() = runTest {
        val repository = mockk<AuthRepository>()
        val longestUsername = "a".repeat(256)
        coEvery { repository.register(longestUsername, "password") } returns Unit
        val viewModel = SignUpViewModel(repository, SavedStateHandle())
        runCurrent()
        viewModel.username.setTextAndPlaceCursorAtEnd(longestUsername + "a")
        viewModel.password.setTextAndPlaceCursorAtEnd("password")
        viewModel.passwordConfirmation.setTextAndPlaceCursorAtEnd("password")

        viewModel.signUp()
        runCurrent()
        assertEquals(
            "Username must be 256 characters or fewer.",
            viewModel.uiState.value.usernameErrorMessage
        )
        coVerify(exactly = 0) { repository.register(any(), any()) }

        viewModel.username.setTextAndPlaceCursorAtEnd(longestUsername)
        viewModel.signUp()
        runCurrent()
        coVerify(exactly = 1) { repository.register(longestUsername, "password") }
        assertNull(viewModel.uiState.value.usernameErrorMessage)
    }

    @Test
    fun `duplicate username is shown as a field error`() = runTest {
        val repository = mockk<AuthRepository>()
        coEvery { repository.register(any(), any()) } throws
            InvalidRegistrationException(setOf(RegistrationFailure.UsernameTaken))
        val viewModel = SignUpViewModel(repository, SavedStateHandle())
        runCurrent()
        viewModel.username.setTextAndPlaceCursorAtEnd("sam")
        viewModel.password.setTextAndPlaceCursorAtEnd("password")
        viewModel.passwordConfirmation.setTextAndPlaceCursorAtEnd("password")

        viewModel.signUp()
        runCurrent()

        assertEquals("That username is already taken.", viewModel.uiState.value.usernameErrorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
