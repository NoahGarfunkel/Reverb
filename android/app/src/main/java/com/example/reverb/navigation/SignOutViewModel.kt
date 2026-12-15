package com.example.reverb.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignOutUiState(
    val isSigningOut: Boolean = false,
    val isSignedOut: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class SignOutViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SignOutUiState())
    val uiState: StateFlow<SignOutUiState> = _uiState.asStateFlow()

    fun signOut() {
        viewModelScope.launch {
            if (_uiState.value.isSigningOut || _uiState.value.isSignedOut) return@launch
            _uiState.update { it.copy(isSigningOut = true, errorMessage = null) }
            try {
                authRepository.signOut()
                _uiState.update { it.copy(isSignedOut = true) }
            } catch (_: DataAccessException) {
                _uiState.update { it.copy(errorMessage = "Couldn’t sign out. Please try again.") }
            } finally {
                _uiState.update { it.copy(isSigningOut = false) }
            }
        }
    }

    fun signOutHandled() {
        _uiState.update { it.copy(isSignedOut = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
