package com.example.reverb.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.reverb.ui.createpost.CreatePostRoute
import com.example.reverb.ui.feed.FeedRoute
import com.example.reverb.ui.profile.ProfileRoute

@Composable
fun ReverbNavigation(
    onSignOut: () -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    val backStack = rememberNavBackStack(Feed)
    val currentRoute = backStack.lastOrNull()
    val showBottomBar = currentRoute == Feed || currentRoute == Profile
    Scaffold(
        snackbarHost = snackbarHost,
        bottomBar = {
            if (showBottomBar) {
                ReverbNavigationBar(
                    currentRoute = currentRoute,
                    onFeedClick = {
                        backStack.clear()
                        backStack.add(Feed)
                    },
                    onProfileClick = {
                        backStack.clear()
                        backStack.add(Profile)
                    }
                )
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(
                    viewModelStoreOwner = rememberViewModelStoreOwner()
                )
            ),
            entryProvider = entryProvider {
                entry<Feed> {
                    FeedRoute(onCreatePost = {
                        if (backStack.lastOrNull() == Feed) backStack.add(CreatePost)
                    })
                }
                entry<Profile> {
                    ProfileRoute(onSignOut = onSignOut)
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

@Composable
private fun ReverbNavigationBar(
    currentRoute: NavKey?,
    onFeedClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == Feed,
            onClick = onFeedClick,
            icon = {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Feed"
                )
            },
            label = { Text("Feed") }
        )
        NavigationBarItem(
            selected = currentRoute == Profile,
            onClick = onProfileClick,
            icon = {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Profile icon"
                )
            },
            label = { Text("Profile") }
        )
    }
}
