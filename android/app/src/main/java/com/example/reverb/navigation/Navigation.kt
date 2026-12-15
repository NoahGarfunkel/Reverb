package com.example.reverb.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.reverb.ui.createpost.CreatePostRoute
import com.example.reverb.ui.feed.FeedRoute
import com.example.reverb.ui.login.LoginRoute
import com.example.reverb.ui.profile.ProfileRoute

@Composable
fun ReverbNavigation() {
    val backStack = rememberNavBackStack(Login)
    val signOutViewModel: SignOutViewModel = hiltViewModel()
    val signOutState by signOutViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val currentRoute = backStack.lastOrNull()
    val showBottomBar = currentRoute == Feed || currentRoute == Profile

    LaunchedEffect(signOutState.isSignedOut) {
        if (signOutState.isSignedOut) {
            backStack.clear()
            backStack.add(Login)
            signOutViewModel.signOutHandled()
        }
    }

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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Feed,
                        onClick = {
                            backStack.clear()
                            backStack.add(Feed)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Feed"
                            )
                        },
                        label = {
                            Text("Feed")
                        }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Profile,
                        onClick = {
                            backStack.clear()
                            backStack.add(Profile)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Profile icon"
                            )
                        },
                        label = {
                            Text("Profile")
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<Feed> {
                    FeedRoute(onCreatePost = {
                        if (backStack.lastOrNull() == Feed) backStack.add(CreatePost)
                    })
                }
                entry<Login> {
                    LoginRoute(onLoginSuccess = {
                        backStack.clear()
                        backStack.add(Feed)
                    })
                }
                entry<Profile>{
                    ProfileRoute(onSignOut = signOutViewModel::signOut)
                }
                entry<CreatePost> {
                    CreatePostRoute(
                        onPostCreated = {
                            if (backStack.lastOrNull() == CreatePost) backStack.removeLastOrNull()
                        }
                    )
                }
            },
            modifier = Modifier.padding(innerPadding)
        )
    }
}
