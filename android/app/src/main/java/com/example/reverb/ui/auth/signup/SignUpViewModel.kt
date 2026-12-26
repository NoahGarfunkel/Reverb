package com.example.reverb.ui.auth.signup

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.example.reverb.BuildConfig
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.InvalidRegistrationException
import com.example.reverb.data.RegistrationFailure
import com.example.reverb.data.repository.AuthRepository
import dev.zacsweers.metro.AppScope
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

data class SignUpUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val usernameErrorMessage: String? = null,
    val passwordErrorMessage: String? = null,
    val passwordConfirmationErrorMessage: String? = null
)

@OptIn(SavedStateHandleSaveableApi::class)
@AssistedInject
class SignUpViewModel(
    private val repository: AuthRepository,
    @Assisted savedStateHandle: SavedStateHandle
) : ViewModel() {
    @AssistedFactory
    @ViewModelAssistedFactoryKey(SignUpViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): SignUpViewModel =
            create(extras.createSavedStateHandle())

        fun create(savedStateHandle: SavedStateHandle): SignUpViewModel
    }

    val username: TextFieldState by savedStateHandle.saveable(saver = TextFieldState.Saver) {
        TextFieldState()
    }
    val password = TextFieldState()
    val passwordConfirmation = TextFieldState()

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            snapshotFlow { username.text.toString() }.collect {
                _uiState.update { state -> state.copy(usernameErrorMessage = null, errorMessage = null) }
            }
        }
        viewModelScope.launch {
            snapshotFlow { password.text.toString() }.collect {
                _uiState.update { state ->
                    state.copy(passwordErrorMessage = null, passwordConfirmationErrorMessage = null, errorMessage = null)
                }
            }
        }
        viewModelScope.launch {
            snapshotFlow { passwordConfirmation.text.toString() }.collect {
                _uiState.update { state -> state.copy(passwordConfirmationErrorMessage = null, errorMessage = null) }
            }
        }
    }

    fun signUp() {
        viewModelScope.launch {
            if (_uiState.value.isLoading) return@launch

            val submittedUsername = username.text.toString()
            val submittedPassword = password.text.toString()

            val validation = SignUpUiState(
                usernameErrorMessage = validateUsername(submittedUsername),
                passwordErrorMessage = validatePassword(submittedPassword),
                passwordConfirmationErrorMessage = validatePasswordConfirmation(
                    submittedPassword,
                    passwordConfirmation.text.toString()
                )
            )

            _uiState.update { validation }
            if (validation.usernameErrorMessage != null || validation.passwordErrorMessage != null ||
                validation.passwordConfirmationErrorMessage != null
            ) {
                return@launch
            }

            register(submittedUsername, submittedPassword)
        }
    }

    private suspend fun register(username: String, password: String) {
        try {
            _uiState.update { SignUpUiState(isLoading = true) }
            repository.register(username, password)
        } catch (exception: InvalidRegistrationException) {
            _uiState.update {
                it.copy(
                    usernameErrorMessage = if (RegistrationFailure.UsernameTaken in exception.failures) {
                        "That username is already taken."
                    } else null,
                    errorMessage = if (RegistrationFailure.Other in exception.failures) {
                        "We couldn’t create your account. Please try again."
                    } else null
                )
            }
        } catch (exception: DataAccessException) {
            val errorMessage = when (exception.failure) {
                DataAccessFailure.Connectivity ->
                    "We couldn’t reach Reverb. Check your connection and try again."
                DataAccessFailure.General,
                DataAccessFailure.OutcomeUnknown -> "We couldn’t complete sign up. Please try again."
            }
            _uiState.update { it.copy(errorMessage = errorMessage) }
        } finally {
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}

private fun validateUsername(username: String): String? = when {
    username.isBlank() -> "Enter a username."
    username.length > 256 -> "Username must be 256 characters or fewer."
    username.any { it !in 'a'..'z' && it !in 'A'..'Z' && it !in '0'..'9' && it !in "-._@+" } ->
        "Use letters, numbers, or - . _ @ + only."
    else -> null
}

private fun validatePassword(password: String): String? {
    if (password.isBlank()) return "Enter a password."
    if (BuildConfig.DEBUG) return null

    val errors = buildList {
        if (password.length < 6) add("Use at least 6 characters.")
        if (password.none { it in 'A'..'Z' }) add("Add an uppercase letter.")
        if (password.none { it in 'a'..'z' }) add("Add a lowercase letter.")
        if (password.none { it in '0'..'9' }) add("Add a number.")
        if (password.none { it !in 'a'..'z' && it !in 'A'..'Z' && it !in '0'..'9' }) {
            add("Add a character other than A-Z, a-z, or 0-9.")
        }
    }
    return errors.takeIf { it.isNotEmpty() }?.joinToString("\n")
}

private fun validatePasswordConfirmation(password: String, passwordConfirmation: String): String? = when {
    passwordConfirmation.isEmpty() -> "Confirm your password."
    password != passwordConfirmation -> "Passwords don’t match."
    else -> null
}
