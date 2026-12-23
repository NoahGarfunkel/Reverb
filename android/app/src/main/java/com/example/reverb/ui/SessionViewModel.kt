package com.example.reverb.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.repository.AuthRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SessionStatus {
    data object Loading : SessionStatus
    data object Error : SessionStatus
    data object SignedIn : SessionStatus
    data object SignedOut : SessionStatus
}

data class SessionUiState(
    val sessionStatus: SessionStatus = SessionStatus.Loading,
    val errorMessage: String? = null
)

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SessionViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()
    private var isSigningOut = false

    init {
        viewModelScope.launch {
            try {
                authRepository.isSignedIn.collect { isSignedIn ->
                    val sessionStatus = if (isSignedIn) SessionStatus.SignedIn else SessionStatus.SignedOut
                    _uiState.update { it.copy(sessionStatus = sessionStatus) }
                }
            } catch (_: DataAccessException) {
                _uiState.update { it.copy(sessionStatus = SessionStatus.Error) }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            if (isSigningOut) return@launch
            isSigningOut = true
            _uiState.update { it.copy(errorMessage = null) }
            try {
                authRepository.signOut()
            } catch (_: DataAccessException) {
                _uiState.update { it.copy(errorMessage = "We couldn’t sign you out. Please try again.") }
            } finally {
                isSigningOut = false
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
