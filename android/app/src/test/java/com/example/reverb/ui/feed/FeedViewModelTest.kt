package com.example.reverb.ui.feed

import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.testing.helloPost
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.repository.PostRepository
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
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(MainDispatcherExtension::class)
class FeedViewModelTest {
    @Test
    fun `failed refresh retains cached posts and successful retry clears error`() = runTest {
        val posts = MutableStateFlow(listOf(helloPost))
        val repository = mockk<PostRepository>()
        every { repository.feed } returns posts
        coEvery { repository.refreshFeed() } throws DataAccessException() andThen Unit
        val viewModel = FeedViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }

        runCurrent()
        assertEquals(listOf(helloPost), viewModel.uiState.value.posts)
        assertEquals("Couldn’t load posts. Pull down to try again.", viewModel.uiState.value.errorMessage)

        viewModel.loadPosts()
        runCurrent()
        assertNull(viewModel.uiState.value.errorMessage)
        assertEquals(listOf(helloPost), viewModel.uiState.value.posts)
    }

    @Test
    fun `feed updates when repository posts change`() = runTest {
        val posts = MutableStateFlow(listOf(helloPost))
        val repository = mockk<PostRepository>()
        every { repository.feed } returns posts
        coEvery { repository.refreshFeed() } returns Unit
        val viewModel = FeedViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        val newPost = helloPost.copy(id = "2", body = "new")
        posts.value = listOf(newPost, helloPost)
        runCurrent()

        assertEquals(listOf(newPost, helloPost), viewModel.uiState.value.posts)
    }
}
