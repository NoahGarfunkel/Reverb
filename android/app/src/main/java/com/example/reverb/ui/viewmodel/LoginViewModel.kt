package com.example.reverb.ui.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isLoggedIn: Boolean = false
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {
    val username = TextFieldState()
    val password = TextFieldState()

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun login() {
        viewModelScope.launch {
            if (_uiState.value.isLoading) return@launch

            try {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }

                repository.login(username.text.toString(), password.text.toString())
                _uiState.update { it.copy(isLoggedIn = true) }
            } catch (exception: DataAccessException) {
                val errorMessage = when (exception.failure) {
                    DataAccessFailure.Connectivity ->
                        "We couldn’t reach Reverb. Check your connection and try again."
                    DataAccessFailure.General -> "We couldn’t sign you in. Please try again."
                }
                _uiState.update { it.copy(errorMessage = errorMessage) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
