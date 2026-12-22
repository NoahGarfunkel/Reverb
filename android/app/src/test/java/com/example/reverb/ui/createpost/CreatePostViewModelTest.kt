package com.example.reverb.ui.createpost

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.testing.helloPost
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.model.Post
import com.example.reverb.data.repository.PostRepository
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
class CreatePostViewModelTest {
    @Test
    fun `connectivity failure can be retried and completed post is not resubmitted`() = runTest {
        val repository = mockk<PostRepository>()
        coEvery { repository.createPost("hello") } throws
            DataAccessException(DataAccessFailure.Connectivity) andThen helloPost
        val viewModel = CreatePostViewModel(repository, SavedStateHandle())
        viewModel.body.setTextAndPlaceCursorAtEnd("hello")

        viewModel.createPost()
        advanceUntilIdle()
        assertEquals(
            "We couldn’t reach Reverb. Check your connection and try again.",
            viewModel.uiState.value.errorMessage
        )
        assertFalse(viewModel.uiState.value.postCreated)

        viewModel.createPost()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.postCreated)
        assertNull(viewModel.uiState.value.errorMessage)

        viewModel.createPost()
        advanceUntilIdle()
        coVerify(exactly = 2) { repository.createPost("hello") }
    }

    @Test
    fun `repeated submission while posting creates only one post`() = runTest {
        val pendingPost = CompletableDeferred<Post>()
        val repository = mockk<PostRepository>()
        coEvery { repository.createPost("hello") } coAnswers { pendingPost.await() }
        val viewModel = CreatePostViewModel(repository, SavedStateHandle())
        viewModel.body.setTextAndPlaceCursorAtEnd("hello")

        viewModel.createPost()
        runCurrent()
        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.createPost()
        runCurrent()
        coVerify(exactly = 1) { repository.createPost("hello") }

        pendingPost.complete(helloPost)
        runCurrent()
        assertTrue(viewModel.uiState.value.postCreated)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
