package com.example.reverb.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.theme.ReverbTheme
import com.example.reverb.ui.viewmodel.LoginUiState
import com.example.reverb.ui.viewmodel.LoginViewModel

@Composable
fun LoginRoute(onLoginSuccess: () -> Unit) {
    val viewModel: LoginViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isLoggedIn) {
        if (uiState.isLoggedIn) onLoginSuccess()
    }

    LoginScreen(
        username = viewModel.username,
        password = viewModel.password,
        uiState = uiState,
        onLogin = viewModel::login
    )
}

@Composable
private fun LoginScreen(
    username: TextFieldState,
    password: TextFieldState,
    uiState: LoginUiState,
    onLogin: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Sign in to Reverb",
            style = MaterialTheme.typography.headlineMedium
        )
        OutlinedTextField(
            state = username,
            label = { Text("Username") },
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
        )
        OutlinedSecureTextField(
            state = password,
            label = { Text("Password") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        if (uiState.errorMessage != null) {
            Text(
                text = uiState.errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
        Button(
            onClick = onLogin,
            enabled = !uiState.isLoading && username.text.isNotBlank() && password.text.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Sign in")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    ReverbTheme {
        LoginScreen(
            username = rememberTextFieldState(),
            password = rememberTextFieldState(),
            uiState = LoginUiState(),
            onLogin = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenLoadingPreview() {
    ReverbTheme {
        LoginScreen(
            username = rememberTextFieldState("noah"),
            password = rememberTextFieldState("secret"),
            uiState = LoginUiState(isLoading = true),
            onLogin = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenErrorPreview() {
    ReverbTheme {
        LoginScreen(
            username = rememberTextFieldState("noah"),
            password = rememberTextFieldState("secret"),
            uiState = LoginUiState(errorMessage = "Couldn’t sign in. Please try again."),
            onLogin = {}
        )
    }
}