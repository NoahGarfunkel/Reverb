package com.example.reverb.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.repository.AuthRepository
import com.example.reverb.data.session.ActiveSession
import com.example.reverb.data.session.SessionGraphOwner
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object Error : SessionState
    data class SignedIn(val session: ActiveSession) : SessionState
    data object SignedOut : SessionState
}

data class SessionUiState(
    val signOutErrorMessage: String? = null
)

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SessionViewModel(
    private val authRepository: AuthRepository,
    sessionGraphOwner: SessionGraphOwner
) : ViewModel() {
    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private var isSigningOut = false

    init {
        viewModelScope.launch {
            try {
                sessionGraphOwner.activeSession.collect { session ->
                    _sessionState.value = if (session != null) {
                        SessionState.SignedIn(session)
                    } else {
                        SessionState.SignedOut
                    }
                }
            } catch (_: DataAccessException) {
                _sessionState.value = SessionState.Error
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            if (isSigningOut) return@launch
            isSigningOut = true
            _uiState.update { it.copy(signOutErrorMessage = null) }
            try {
                authRepository.signOut()
            } catch (_: DataAccessException) {
                _uiState.update { it.copy(signOutErrorMessage = "We couldn’t sign you out. Please try again.") }
            } finally {
                isSigningOut = false
            }
        }
    }

    fun clearSignOutError() {
        _uiState.update { it.copy(signOutErrorMessage = null) }
    }
}
