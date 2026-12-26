package com.example.reverb

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.ReverbApp
import com.example.reverb.ui.SessionState
import com.example.reverb.ui.SessionViewModel
import com.example.reverb.ui.SessionStatus
import com.example.reverb.ui.theme.ReverbTheme
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.metroViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        var keepSplashScreen = true
        splashScreen.setKeepOnScreenCondition { keepSplashScreen }
        enableEdgeToEdge()

        setContent {
            val factory = (application as ReverbApplication).graph.metroViewModelFactory
            CompositionLocalProvider(LocalMetroViewModelFactory provides factory) {
                val sessionViewModel: SessionViewModel = metroViewModel()
                val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
                val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
                val currentSessionState = sessionState

                val sessionStatus = when (currentSessionState) {
                    SessionState.Loading -> SessionStatus.Loading
                    SessionState.Error -> SessionStatus.Error
                    SessionState.SignedOut -> SessionStatus.SignedOut
                    is SessionState.SignedIn -> SessionStatus.SignedIn
                }
                val isSessionLoading = sessionStatus == SessionStatus.Loading

                ReverbTheme {
                    val sessionFactory = (currentSessionState as? SessionState.SignedIn)
                        ?.session?.graph?.sessionViewModelFactory
                    CompositionLocalProvider(LocalMetroViewModelFactory provides (sessionFactory ?: factory)) {
                        ReverbApp(
                            sessionStatus = sessionStatus,
                            uiState = uiState,
                            onSignOut = sessionViewModel::signOut,
                            onSignOutErrorConsumed = sessionViewModel::clearSignOutError
                        )
                    }
                }

                // Release the splash after the resolved content has been applied.
                SideEffect { keepSplashScreen = isSessionLoading }
            }
        }
    }
}