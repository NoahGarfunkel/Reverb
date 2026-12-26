package com.example.reverb.ui.auth.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.InvalidCredentialsException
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

data class SignInUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class SignInViewModel(
    private val repository: AuthRepository
) : ViewModel() {
    val username = TextFieldState()
    val password = TextFieldState()

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun signIn() {
        viewModelScope.launch {
            if (_uiState.value.isLoading) return@launch
            try {
                _uiState.update { SignInUiState(isLoading = true) }
                repository.login(username.text.toString(), password.text.toString())
            } catch (_: InvalidCredentialsException) {
                _uiState.update {
                    it.copy(errorMessage = "Incorrect username or password. Please try again.")
                }
            } catch (exception: DataAccessException) {
                val errorMessage = when (exception.failure) {
                    DataAccessFailure.Connectivity ->
                        "We couldn’t reach Reverb. Check your connection and try again."
                    DataAccessFailure.General,
                    DataAccessFailure.OutcomeUnknown -> "We couldn’t sign you in. Please try again."
                }
                _uiState.update { it.copy(errorMessage = errorMessage) }
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
