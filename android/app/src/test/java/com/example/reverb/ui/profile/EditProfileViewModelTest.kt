package com.example.reverb.ui.profile

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.model.Profile
import com.example.reverb.data.repository.ProfileRepository
import com.example.reverb.testing.MainDispatcherExtension
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class EditProfileViewModelTest {
    private val profile = Profile(username = "sam", postCount = 1, displayName = "Sam", bio = "bio")

    @Test
    fun `blank name is not saved and successful save is not repeated`() = runTest {
        val repository = mockk<ProfileRepository>()
        every { repository.profile } returns MutableStateFlow(profile)
        coEvery { repository.updateAuthenticatedUserProfile(any(), any()) } returns profile
        val viewModel = EditProfileViewModel(repository, SavedStateHandle())
        assertEquals("Sam", viewModel.displayName.text.toString())

        viewModel.displayName.setTextAndPlaceCursorAtEnd(" ")
        viewModel.saveProfile()
        // Run queued work so an incorrectly launched save cannot escape verification.
        runCurrent()
        coVerify(exactly = 0) { repository.updateAuthenticatedUserProfile(any(), any()) }

        viewModel.displayName.setTextAndPlaceCursorAtEnd("New")
        viewModel.bio.setTextAndPlaceCursorAtEnd("Updated")
        viewModel.saveProfile()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSaved)

        viewModel.saveProfile()
        runCurrent()
        coVerify(exactly = 1) { repository.updateAuthenticatedUserProfile("New", "Updated") }
    }

    @Test
    fun `failed save preserves the draft and allows retry`() = runTest {
        val repository = mockk<ProfileRepository>()
        every { repository.profile } returns MutableStateFlow(profile)
        coEvery { repository.updateAuthenticatedUserProfile("New", "bio") } throws
            DataAccessException(DataAccessFailure.Connectivity) andThen profile
        val viewModel = EditProfileViewModel(repository, SavedStateHandle())
        viewModel.displayName.setTextAndPlaceCursorAtEnd("New")

        viewModel.saveProfile()
        advanceUntilIdle()
        assertEquals(
            "We couldn’t reach Reverb. Check your connection and try again.",
            viewModel.uiState.value.errorMessage
        )
        assertEquals("New", viewModel.displayName.text.toString())
        assertFalse(viewModel.uiState.value.isSaved)

        viewModel.saveProfile()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `failed profile load blocks saving until retry loads profile`() = runTest {
        val repository = mockk<ProfileRepository>()
        every { repository.profile } returns MutableStateFlow(null)
        coEvery { repository.getCachedOrLoadProfile() } throws DataAccessException() andThen profile
        val viewModel = EditProfileViewModel(repository, SavedStateHandle())
        runCurrent()

        assertFalse(viewModel.uiState.value.isProfileLoaded)
        assertEquals("We couldn’t load your profile. Try again.", viewModel.uiState.value.errorMessage)

        viewModel.displayName.setTextAndPlaceCursorAtEnd("Unsaved")
        viewModel.saveProfile()
        runCurrent()
        coVerify(exactly = 0) { repository.updateAuthenticatedUserProfile(any(), any()) }

        viewModel.loadProfile()
        runCurrent()
        assertTrue(viewModel.uiState.value.isProfileLoaded)
        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals("Sam", viewModel.displayName.text.toString())
        assertEquals("bio", viewModel.bio.text.toString())
    }
}
