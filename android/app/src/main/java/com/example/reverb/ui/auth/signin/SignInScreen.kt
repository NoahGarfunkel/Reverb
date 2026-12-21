package com.example.reverb.ui.auth.signin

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.components.ErrorMessage
import com.example.reverb.ui.components.SubmitButton
import com.example.reverb.ui.theme.FormContentMaxWidth
import com.example.reverb.ui.theme.ReverbTheme

@Composable
internal fun SignInRoute(onOpenSignUp: () -> Unit) {
    val viewModel: SignInViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SignInScreen(
        username = viewModel.username,
        password = viewModel.password,
        uiState = uiState,
        onSignIn = viewModel::signIn,
        onOpenSignUp = {
            if (!viewModel.uiState.value.isLoading) onOpenSignUp()
        }
    )
}

@Composable
private fun SignInScreen(
    username: TextFieldState,
    password: TextFieldState,
    uiState: SignInUiState,
    onSignIn: () -> Unit,
    onOpenSignUp: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = FormContentMaxWidth).fillMaxWidth().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Sign in to Reverb", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            state = username,
            label = { Text("Username") },
            enabled = !uiState.isLoading,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                .semantics { contentType = ContentType.Username }
        )
        OutlinedSecureTextField(
            state = password,
            label = { Text("Password") },
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                .semantics { contentType = ContentType.Password }
        )
        ErrorMessage(uiState.errorMessage, modifier = Modifier.padding(top = 8.dp))
        SubmitButton(
            label = "Sign in",
            isLoading = uiState.isLoading,
            enabled = username.text.isNotBlank() && password.text.isNotBlank(),
            onClick = onSignIn,
            modifier = Modifier.padding(top = 16.dp)
        )
        TextButton(onClick = onOpenSignUp, enabled = !uiState.isLoading) {
            Text("Need an account? Sign up")
        }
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
private fun SignInScreenPreview() {
    ReverbTheme {
        SignInScreen(
            username = rememberTextFieldState(),
            password = rememberTextFieldState(),
            uiState = SignInUiState(),
            onSignIn = {},
            onOpenSignUp = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SignInScreenLoadingPreview() {
    ReverbTheme {
        SignInScreen(
            username = rememberTextFieldState("noah"),
            password = rememberTextFieldState("secret"),
            uiState = SignInUiState(isLoading = true),
            onSignIn = {},
            onOpenSignUp = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SignInScreenErrorPreview() {
    ReverbTheme {
        SignInScreen(
            username = rememberTextFieldState("noah"),
            password = rememberTextFieldState("secret"),
            uiState = SignInUiState(errorMessage = "Couldn’t sign in. Please try again."),
            onSignIn = {},
            onOpenSignUp = {}
        )
    }
}
