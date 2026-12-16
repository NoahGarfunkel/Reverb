package com.example.reverb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.ReverbApp
import com.example.reverb.ui.SessionStatus
import com.example.reverb.ui.SessionViewModel
import com.example.reverb.ui.theme.ReverbTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var keepSplashScreen = true
        splashScreen.setKeepOnScreenCondition { keepSplashScreen }
        enableEdgeToEdge()

        setContent {
            val sessionViewModel: SessionViewModel = hiltViewModel()
            val sessionUiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
            val isSessionLoading = sessionUiState.sessionStatus == SessionStatus.Loading

            ReverbTheme {
                ReverbApp(
                    sessionUiState = sessionUiState,
                    onSignOut = sessionViewModel::signOut,
                    onErrorSnackbarFinished = sessionViewModel::clearError
                )
            }

            // Release the splash after the resolved content has been applied.
            SideEffect { keepSplashScreen = isSessionLoading }
        }
    }
}