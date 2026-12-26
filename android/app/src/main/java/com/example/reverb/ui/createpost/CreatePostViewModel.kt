package com.example.reverb.ui.createpost

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.session.SessionScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreatePostUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val postCreated: Boolean = false
)

@OptIn(SavedStateHandleSaveableApi::class)
@AssistedInject
class CreatePostViewModel(
    private val repository: PostRepository,
    @Assisted savedStateHandle: SavedStateHandle
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(CreatePostViewModel::class)
    @ContributesIntoMap(SessionScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): CreatePostViewModel =
            create(extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): CreatePostViewModel
    }

    val body: TextFieldState by savedStateHandle.saveable(saver = TextFieldState.Saver) {
        TextFieldState()
    }

    private val _uiState = MutableStateFlow(CreatePostUiState())
    val uiState: StateFlow<CreatePostUiState> = _uiState.asStateFlow()

    fun createPost() {
        viewModelScope.launch {
            if (_uiState.value.isLoading || _uiState.value.postCreated) return@launch

            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                repository.createPost(body.text.toString())
                _uiState.update { it.copy(postCreated = true) }
            } catch (exception: DataAccessException) {
                val errorMessage = when (exception.failure) {
                    DataAccessFailure.Connectivity ->
                        "We couldn’t reach Reverb. Check your connection and try again."
                    DataAccessFailure.General,
                    DataAccessFailure.OutcomeUnknown ->
                        "We couldn’t create your post. Please try again."
                }
                _uiState.update { it.copy(errorMessage = errorMessage) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
