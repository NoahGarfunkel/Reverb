package com.example.reverb.ui

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.navigation.ReverbNavigation

@Composable
fun ReverbApp() {
    val signOutViewModel: SignOutViewModel = hiltViewModel()
    val signOutState by signOutViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(signOutState.errorMessage) {
        val message = signOutState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            signOutViewModel.clearError()
        }
    }

    ReverbNavigation(
        onSignOut = signOutViewModel::signOut,
        isSignedOut = signOutState.isSignedOut,
        onSignOutHandled = signOutViewModel::signOutHandled,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    )
}
