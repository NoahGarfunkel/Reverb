package com.example.reverb.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.Post
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.session.SessionScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

private data class FeedLoadState(
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)

data class FeedUiState(
    val posts: List<Post> = emptyList(),
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)

@Inject
@ViewModelKey
@ContributesIntoMap(SessionScope::class)
class FeedViewModel(
    private val postRepository: PostRepository
) : ViewModel() {
    private val _loadState = MutableStateFlow(FeedLoadState())
    private var refreshJob: Job? = null
    val uiState: StateFlow<FeedUiState> =
        combine(_loadState, postRepository.feed) { loadState, posts ->
            FeedUiState(
                posts = posts,
                errorMessage = loadState.errorMessage,
                isLoading = loadState.isLoading
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FeedUiState()
        )

    init {
        loadPosts()
    }

    fun loadPosts() {
        refreshJob?.cancel()
        _loadState.update { it.copy(isLoading = true, errorMessage = null) }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = currentCoroutineContext().job
            try {
                postRepository.refreshFeed()
            } catch (_: DataAccessException) {
                _loadState.update {
                    it.copy(errorMessage = "Couldn’t load posts. Pull down to try again.")
                }
            } finally {
                if (refreshJob === currentJob) {
                    refreshJob = null
                    _loadState.update { it.copy(isLoading = false) }
                }
            }
        }
        refreshJob = job
        job.start()
    }

    fun clearError() {
        _loadState.update { it.copy(errorMessage = null) }
    }
}
