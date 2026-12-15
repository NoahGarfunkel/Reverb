package com.example.reverb.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.model.Post
import com.example.reverb.data.repository.PostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val posts: List<Post> = emptyList(),
    val postsErrorMessage: String? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: PostRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadPosts()
    }

    fun loadPosts() {
        viewModelScope.launch {
            if (_uiState.value.isLoading) return@launch

            try {
                _uiState.update { it.copy(isLoading = true, postsErrorMessage = null) }
                val posts = repository.getAuthenticatedUserPosts()
                _uiState.update { it.copy(posts = posts) }
            } catch (_: DataAccessException) {
                _uiState.update {
                    it.copy(postsErrorMessage = "Couldn’t load posts. Pull down to try again.")
                }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }

        }
    }

    fun clearPostsError() {
        _uiState.update { it.copy(postsErrorMessage = null) }
    }
}
