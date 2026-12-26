package com.example.reverb.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.reverb.ui.components.SnackbarQueue
import com.example.reverb.ui.navigation.signedin.SignedInNavigation
import com.example.reverb.ui.navigation.signedout.SignedOutNavigation

private const val SIGNED_IN_CONTENT_KEY = "signedInContent"

@Composable
fun ReverbApp(
    sessionStatus: SessionStatus,
    uiState: SessionUiState,
    onSignOut: () -> Unit,
    onSignOutErrorConsumed: () -> Unit
) {
    val signedInContentStateHolder = rememberSaveableStateHolder()

    when (sessionStatus) {
        SessionStatus.Loading -> Unit
        SessionStatus.Error -> {
            Scaffold { padding ->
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
                val snackbarQueue = rememberSaveable(saver = SnackbarQueue.Saver) { SnackbarQueue() }
                LaunchedEffect(uiState.signOutErrorMessage) {
                    uiState.signOutErrorMessage?.let { message ->
                        snackbarQueue.enqueue(message)
                        onSignOutErrorConsumed()
                    }
                }

                SignedInNavigation(
                    onSignOut = onSignOut,
                    snackbarQueue = snackbarQueue
                )
            }
        }
        SessionStatus.SignedOut -> {
            SideEffect { signedInContentStateHolder.removeState(SIGNED_IN_CONTENT_KEY) }

            Scaffold { padding ->
                SignedOutNavigation(modifier = Modifier.padding(padding))
            }
        }
    }
}
