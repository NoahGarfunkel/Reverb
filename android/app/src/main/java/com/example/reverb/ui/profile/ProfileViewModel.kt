package com.example.reverb.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.Post
import com.example.reverb.data.model.Profile
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.repository.ProfileRepository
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

private data class ProfileLoadState(
    val errorMessage: String? = null,
    val isProfileLoading: Boolean = false,
    val isPostsLoading: Boolean = false
)

data class ProfileUiState(
    val profile: Profile? = null,
    val posts: List<Post> = emptyList(),
    val errorMessage: String? = null,
    val isProfileLoading: Boolean = false,
    val isPostsLoading: Boolean = false
) {
    val isLoading: Boolean
        get() = isProfileLoading || isPostsLoading
}

@Inject
@ViewModelKey
@ContributesIntoMap(SessionScope::class)
class ProfileViewModel(
    private val postRepository: PostRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {
    private val _loadState = MutableStateFlow(ProfileLoadState())
    private var profileRefreshJob: Job? = null
    private var postsRefreshJob: Job? = null
    val uiState: StateFlow<ProfileUiState> =
        combine(_loadState, profileRepository.profile, postRepository.profilePosts) { loadState, profile, posts ->
            ProfileUiState(
                profile = profile,
                posts = posts,
                errorMessage = loadState.errorMessage,
                isProfileLoading = loadState.isProfileLoading,
                isPostsLoading = loadState.isPostsLoading
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProfileUiState()
        )

    init {
        loadProfile()
    }

    fun loadProfile() {
        _loadState.update { it.copy(errorMessage = null) }
        loadProfileInfo()
        loadPosts()
    }

    private fun loadProfileInfo() {
        profileRefreshJob?.cancel()
        _loadState.update { it.copy(isProfileLoading = true) }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = currentCoroutineContext().job
            try {
                profileRepository.refreshAuthenticatedUserProfile()
            } catch (_: DataAccessException) {
                _loadState.update {
                    it.copy(errorMessage = "We couldn’t load your profile. Pull down to try again.")
                }
            } finally {
                if (profileRefreshJob === currentJob) {
                    profileRefreshJob = null
                    _loadState.update { it.copy(isProfileLoading = false) }
                }
            }
        }
        profileRefreshJob = job
        job.start()
    }

    private fun loadPosts() {
        postsRefreshJob?.cancel()
        _loadState.update { it.copy(isPostsLoading = true) }
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            val currentJob = currentCoroutineContext().job
            try {
                postRepository.refreshProfilePosts()
            } catch (_: DataAccessException) {
                _loadState.update {
                    it.copy(errorMessage = "We couldn’t load your posts. Pull down to try again.")
                }
            } finally {
                if (postsRefreshJob === currentJob) {
                    postsRefreshJob = null
                    _loadState.update { it.copy(isPostsLoading = false) }
                }
            }
        }
        postsRefreshJob = job
        job.start()
    }

    fun clearError() {
        _loadState.update { it.copy(errorMessage = null) }
    }
}
