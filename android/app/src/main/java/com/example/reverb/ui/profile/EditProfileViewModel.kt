package com.example.reverb.ui.profile

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.model.Profile
import com.example.reverb.data.repository.ProfileRepository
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

data class EditProfileUiState(
    val isLoading: Boolean = false,
    val isProfileLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val isSaved: Boolean = false
)

@OptIn(SavedStateHandleSaveableApi::class)
@AssistedInject
class EditProfileViewModel(
    private val profileRepository: ProfileRepository,
    @Assisted private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(EditProfileViewModel::class)
    @ContributesIntoMap(SessionScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): EditProfileViewModel =
            create(extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): EditProfileViewModel
    }

    val displayName = savedStateHandle.saveable(key = "displayNameField", saver = TextFieldState.Saver) {
        TextFieldState()
    }
    val bio = savedStateHandle.saveable(key = "bioField", saver = TextFieldState.Saver) {
        TextFieldState()
    }
    private val _uiState = MutableStateFlow(
        EditProfileUiState(
            isProfileLoaded = savedStateHandle.get<Boolean>("profileDraftInitialized") == true
        )
    )
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        if (!_uiState.value.isProfileLoaded) {
            val profile = profileRepository.profile.value
            if (profile != null) initializeDraft(profile) else loadProfile()
        }
    }

    private fun initializeDraft(profile: Profile) {
        displayName.setTextAndPlaceCursorAtEnd(profile.displayName)
        bio.setTextAndPlaceCursorAtEnd(profile.bio)
        savedStateHandle["profileDraftInitialized"] = true
        _uiState.update { it.copy(isProfileLoaded = true, errorMessage = null) }
    }

    fun loadProfile() {
        if (_uiState.value.isProfileLoaded || _uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                initializeDraft(profileRepository.getCachedOrLoadProfile())
            } catch (exception: DataAccessException) {
                val errorMessage = when (exception.failure) {
                    DataAccessFailure.Connectivity ->
                        "We couldn’t reach Reverb. Check your connection and try again."
                    DataAccessFailure.General,
                    DataAccessFailure.OutcomeUnknown -> "We couldn’t load your profile. Try again."
                }
                _uiState.update { it.copy(errorMessage = errorMessage) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun saveProfile() {
        val state = _uiState.value
        val name = displayName.text.toString()
        val bioText = bio.text.toString()
        if (!state.isProfileLoaded || state.isSaving ||
            state.isSaved || name.isBlank()
        ) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                profileRepository.updateAuthenticatedUserProfile(name, bioText)
                _uiState.update { it.copy(isSaved = true) }
            } catch (exception: DataAccessException) {
                val errorMessage = when (exception.failure) {
                    DataAccessFailure.Connectivity ->
                        "We couldn’t reach Reverb. Check your connection and try again."
                    DataAccessFailure.General,
                    DataAccessFailure.OutcomeUnknown -> "We couldn’t save your profile. Try again."
                }
                _uiState.update { it.copy(errorMessage = errorMessage) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
