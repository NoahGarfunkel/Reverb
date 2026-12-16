package com.example.reverb.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.login.Login
import com.example.reverb.ui.navigation.ReverbNavigation

private const val SIGNED_IN_CONTENT_KEY = "signedInContent"

@Composable
fun ReverbApp() {
    val sessionViewModel: SessionViewModel = hiltViewModel()
    val sessionUiState by sessionViewModel.uiState.collectAsStateWithLifecycle()

    ReverbAppContent(
        sessionUiState = sessionUiState,
        onSignOut = sessionViewModel::signOut,
        onErrorSnackbarFinished = sessionViewModel::clearError
    )
}

@Composable
private fun ReverbAppContent(
    sessionUiState: SessionUiState,
    onSignOut: () -> Unit,
    onErrorSnackbarFinished: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val signedInContentStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(sessionUiState.errorMessage) {
        val message = sessionUiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            onErrorSnackbarFinished()
        }
    }

    when (sessionUiState.sessionStatus) {
        SessionStatus.Loading -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        }
        SessionStatus.Error -> {
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("We couldn’t start Reverb. Please close and reopen the app.")
                }
            }
        }
        SessionStatus.SignedIn -> {
            signedInContentStateHolder.SaveableStateProvider(SIGNED_IN_CONTENT_KEY) {
                ReverbNavigation(
                    onSignOut = onSignOut,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                )
            }
        }
        SessionStatus.SignedOut -> {
            SideEffect { signedInContentStateHolder.removeState(SIGNED_IN_CONTENT_KEY) }

            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                Box(Modifier.padding(padding)) {
                    Login()
                }
            }
        }
    }
}
