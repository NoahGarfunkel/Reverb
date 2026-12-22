package com.example.reverb.ui.profile

import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.testing.helloPost
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.Profile
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.repository.ProfileRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class ProfileViewModelTest {
    @Test
    fun `failed posts refresh retains cached profile and posts`() = runTest {
        val profile = Profile(username = "sam", postCount = 1, displayName = "Sam", bio = "bio")
        val profiles = mockk<ProfileRepository>()
        val posts = mockk<PostRepository>()
        every { profiles.profile } returns MutableStateFlow(profile)
        every { posts.profilePosts } returns MutableStateFlow(listOf(helloPost))
        coEvery { profiles.getAuthenticatedUserProfile() } returns profile
        coEvery { posts.refreshProfilePosts() } throws DataAccessException()
        val viewModel = ProfileViewModel(posts, profiles)
        backgroundScope.launch { viewModel.uiState.collect {} }

        runCurrent()

        assertEquals(profile, viewModel.uiState.value.profile)
        assertEquals(listOf(helloPost), viewModel.uiState.value.posts)
        assertEquals(
            "We couldn’t load your posts. Pull down to try again.",
            viewModel.uiState.value.errorMessage
        )
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
