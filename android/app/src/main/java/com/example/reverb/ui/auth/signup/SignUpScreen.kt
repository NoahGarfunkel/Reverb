package com.example.reverb.ui.auth.signup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.components.BackHeader
import com.example.reverb.ui.components.ErrorMessage
import com.example.reverb.ui.components.SubmitButton
import com.example.reverb.ui.theme.FormContentMaxWidth
import com.example.reverb.ui.theme.ReverbTheme
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable
internal fun SignUpRoute(onBack: () -> Unit) {
    val viewModel: SignUpViewModel = assistedMetroViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SignUpScreen(
        username = viewModel.username,
        password = viewModel.password,
        passwordConfirmation = viewModel.passwordConfirmation,
        uiState = uiState,
        onSignUp = viewModel::signUp,
        onBack = onBack
    )
}

@Composable
private fun SignUpScreen(
    username: TextFieldState,
    password: TextFieldState,
    passwordConfirmation: TextFieldState,
    uiState: SignUpUiState,
    onSignUp: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = FormContentMaxWidth).fillMaxWidth().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BackHeader(
            title = "Sign up",
            onBack = onBack,
            backEnabled = !uiState.isLoading
        )
        OutlinedTextField(
            state = username,
            label = { Text("Username") },
            enabled = !uiState.isLoading,
            isError = uiState.usernameErrorMessage != null,
            supportingText = uiState.usernameErrorMessage?.let { error -> { Text(error) } },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                .semantics { contentType = ContentType.NewUsername }
        )
        OutlinedSecureTextField(
            state = password,
            label = { Text("Password") },
            enabled = !uiState.isLoading,
            isError = uiState.passwordErrorMessage != null,
            supportingText = uiState.passwordErrorMessage?.let { error -> { Text(error) } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                .semantics { contentType = ContentType.NewPassword }
        )
        Text(
            text = buildAnnotatedString {
                append("Password requirements:")
                withBulletList {
                    withBulletListItem { append("At least 6 characters") }
                    withBulletListItem { append("An uppercase letter (A-Z)") }
                    withBulletListItem { append("A lowercase letter (a-z)") }
                    withBulletListItem { append("A number (0-9)") }
                    withBulletListItem { append("A character other than A-Z, a-z, or 0-9") }
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        OutlinedSecureTextField(
            state = passwordConfirmation,
            label = { Text("Confirm password") },
            enabled = !uiState.isLoading,
            isError = uiState.passwordConfirmationErrorMessage != null,
            supportingText = uiState.passwordConfirmationErrorMessage?.let { error -> { Text(error) } },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                .semantics { contentType = ContentType.NewPassword }
        )
        ErrorMessage(uiState.errorMessage, modifier = Modifier.padding(top = 8.dp))
        SubmitButton(
            label = "Sign up",
            isLoading = uiState.isLoading,
            enabled = username.text.isNotBlank() && password.text.isNotBlank() &&
                passwordConfirmation.text.isNotBlank(),
            onClick = onSignUp,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Preview(name = "Default", showBackground = true)
@Preview(name = "Wider", showBackground = true, widthDp = 731, heightDp = 600)
@Preview(
    name = "Narrow, large text",
    showBackground = true,
    widthDp = 320,
    heightDp = 600,
    fontScale = 2f
)
@Composable
private fun SignUpScreenPreview() {
    ReverbTheme {
        SignUpScreen(
            username = rememberTextFieldState(),
            password = rememberTextFieldState(),
            passwordConfirmation = rememberTextFieldState(),
            uiState = SignUpUiState(),
            onSignUp = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpScreenLoadingPreview() {
    ReverbTheme {
        SignUpScreen(
            username = rememberTextFieldState("ace"),
            password = rememberTextFieldState("Password1!"),
            passwordConfirmation = rememberTextFieldState("Password1!"),
            uiState = SignUpUiState(isLoading = true),
            onSignUp = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpScreenValidationErrorsPreview() {
    ReverbTheme {
        SignUpScreen(
            username = rememberTextFieldState("invalid username"),
            password = rememberTextFieldState("short"),
            passwordConfirmation = rememberTextFieldState("different"),
            uiState = SignUpUiState(
                usernameErrorMessage = "Use letters, numbers, or - . _ @ + only.",
                passwordErrorMessage = "Use at least 6 characters.",
                passwordConfirmationErrorMessage = "Passwords don’t match."
            ),
            onSignUp = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpScreenConnectionErrorPreview() {
    ReverbTheme {
        SignUpScreen(
            username = rememberTextFieldState("ace"),
            password = rememberTextFieldState("Password1!"),
            passwordConfirmation = rememberTextFieldState("Password1!"),
            uiState = SignUpUiState(errorMessage = "We couldn’t reach Reverb. Check your connection and try again."),
            onSignUp = {},
            onBack = {}
        )
    }
}
