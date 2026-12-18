package com.example.reverb.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.Post
import com.example.reverb.data.model.Profile
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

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

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val postRepository: PostRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        _uiState.update { it.copy(errorMessage = null) }
        loadProfileInfo()
        loadPosts()
    }

    private fun loadProfileInfo() {
        viewModelScope.launch {
            if (_uiState.value.isProfileLoading) return@launch

            _uiState.update { it.copy(isProfileLoading = true) }
            try {
                val profile = profileRepository.getAuthenticatedUserProfile()
                _uiState.update { it.copy(profile = profile) }
            } catch (_: DataAccessException) {
                _uiState.update {
                    it.copy(errorMessage = "We couldn’t load your profile. Pull down to try again.")
                }
            } finally {
                _uiState.update { it.copy(isProfileLoading = false) }
            }
        }
    }

    private fun loadPosts() {
        viewModelScope.launch {
            if (_uiState.value.isPostsLoading) return@launch

            _uiState.update { it.copy(isPostsLoading = true) }
            try {
                val posts = postRepository.getAuthenticatedUserPosts()
                _uiState.update { it.copy(posts = posts) }
            } catch (_: DataAccessException) {
                _uiState.update {
                    it.copy(errorMessage = "We couldn’t load your posts. Pull down to try again.")
                }
            } finally {
                _uiState.update { it.copy(isPostsLoading = false) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
