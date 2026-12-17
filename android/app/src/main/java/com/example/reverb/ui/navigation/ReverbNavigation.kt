package com.example.reverb.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.entryProvider
import com.example.reverb.ui.createpost.CreatePostRoute
import com.example.reverb.ui.feed.FeedRoute
import com.example.reverb.ui.profile.ProfileRoute

@Composable
fun ReverbNavigation(
    onSignOut: () -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    val navigationState = rememberReverbNavigationState()
    val navigator = remember(navigationState) { ReverbNavigator(navigationState) }
    val entryProvider = entryProvider {
        entry<Feed> {
            FeedRoute(onCreatePost = navigator::openCreatePost)
        }
        entry<Profile> {
            ProfileRoute(onSignOut = onSignOut)
        }
        entry<CreatePost> {
            CreatePostRoute(
                onBack = navigator::goBack,
                onPostCreated = navigator::closeCreatePost
            )
        }
    }
    val entries = navigationState.toDecoratedEntries(entryProvider)

    ReverbNavigationLayout(
        entries = entries,
        selectedDestination = navigationState.topLevelRoute,
        showBottomBar = navigationState.showBottomBar,
        onFeedClick = { navigator.selectTopLevelRoute(Feed) },
        onProfileClick = { navigator.selectTopLevelRoute(Profile) },
        onBack = navigator::goBack,
        snackbarHost = snackbarHost
    )
}
