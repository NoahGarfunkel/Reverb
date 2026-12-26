package com.example.reverb.ui.profile

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.Profile
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.repository.ProfileRepository
import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.testing.helloPost
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class ProfileViewModelTest {
    @Test
    fun `either or both refresh failures report the same error`() = runTest {
        val profile = Profile(username = "sam", postCount = 1, displayName = "Sam", bio = "bio")
        for ((profileFails, postsFail) in listOf(true to false, false to true, true to true)) {
            val profiles = mockk<ProfileRepository>()
            val posts = mockk<PostRepository>()
            every { profiles.profile } returns MutableStateFlow(profile)
            every { posts.profilePosts } returns MutableStateFlow(listOf(helloPost))
            coEvery { profiles.refreshAuthenticatedUserProfile() } coAnswers {
                if (profileFails) throw DataAccessException()
                profile
            }
            coEvery { posts.refreshProfilePosts() } coAnswers {
                if (postsFail) throw DataAccessException()
            }
            val viewModel = ProfileViewModel(posts, profiles)
            backgroundScope.launch { viewModel.uiState.collect {} }
            runCurrent()

            assertEquals(
                "We couldn’t load all your profile information. Pull down to try again.",
                viewModel.uiState.value.errorMessage
            )
            assertFalse(viewModel.uiState.value.isLoading)

            viewModel.clearError()
            runCurrent()
            assertNull(viewModel.uiState.value.errorMessage)
        }
    }

    @Test
    fun `failed posts refresh retains cached profile and posts`() = runTest {
        val profile = Profile(username = "sam", postCount = 1, displayName = "Sam", bio = "bio")
        val profiles = mockk<ProfileRepository>()
        val posts = mockk<PostRepository>()
        every { profiles.profile } returns MutableStateFlow(profile)
        every { posts.profilePosts } returns MutableStateFlow(listOf(helloPost))
        coEvery { profiles.refreshAuthenticatedUserProfile() } returns profile
        coEvery { posts.refreshProfilePosts() } throws DataAccessException()
        val viewModel = ProfileViewModel(posts, profiles)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        assertEquals(profile, viewModel.uiState.value.profile)
        assertEquals(listOf(helloPost), viewModel.uiState.value.posts)
        assertEquals(
            "We couldn’t load all your profile information. Pull down to try again.",
            viewModel.uiState.value.errorMessage
        )
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `new refresh clears an unconsumed error while loading`() = runTest {
        val profile = Profile(username = "sam", postCount = 1, displayName = "Sam", bio = "bio")
        val profiles = mockk<ProfileRepository>()
        val posts = mockk<PostRepository>()
        val pendingPosts = CompletableDeferred<Unit>()
        var postRequests = 0
        every { profiles.profile } returns MutableStateFlow(profile)
        every { posts.profilePosts } returns MutableStateFlow(emptyList())
        coEvery { profiles.refreshAuthenticatedUserProfile() } returns profile
        coEvery { posts.refreshProfilePosts() } coAnswers {
            if (++postRequests == 1) throw DataAccessException()
            pendingPosts.await()
        }
        val viewModel = ProfileViewModel(posts, profiles)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        assertEquals(
            "We couldn’t load all your profile information. Pull down to try again.",
            viewModel.uiState.value.errorMessage
        )

        viewModel.loadProfile()
        runCurrent()
        assertNull(viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.isLoading)

        pendingPosts.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `new profile refresh keeps loading when prior requests finish late`() = runTest {
        val profile = Profile(username = "sam", postCount = 1, displayName = "Sam", bio = "bio")
        val profiles = mockk<ProfileRepository>()
        val posts = mockk<PostRepository>()
        val first = CompletableDeferred<Unit>()
        val second = CompletableDeferred<Unit>()
        var profileRequests = 0
        var postRequests = 0
        every { profiles.profile } returns MutableStateFlow(profile)
        every { posts.profilePosts } returns MutableStateFlow(emptyList())
        coEvery { profiles.refreshAuthenticatedUserProfile() } coAnswers {
            if (++profileRequests == 1) withContext(NonCancellable) { first.await() } else second.await()
            profile
        }
        coEvery { posts.refreshProfilePosts() } coAnswers {
            if (++postRequests == 1) withContext(NonCancellable) { first.await() } else second.await()
        }
        val viewModel = ProfileViewModel(posts, profiles)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        viewModel.loadProfile()
        runCurrent()
        first.complete(Unit)
        runCurrent()
        assertTrue(viewModel.uiState.value.isProfileLoading)
        assertTrue(viewModel.uiState.value.isPostsLoading)
        second.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
