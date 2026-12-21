package com.example.reverb.ui.navigation.signedin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import com.example.reverb.ui.createpost.CreatePostRoute
import com.example.reverb.ui.feed.FeedRoute
import com.example.reverb.ui.profile.EditProfileRoute
import com.example.reverb.ui.profile.ProfileRoute

@Composable
fun SignedInNavigation(
    onSignOut: () -> Unit,
    snackbarHost: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val navigationState = rememberNavigationState()
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val entryProvider = entryProvider {
        entry<Feed> {
            FeedRoute(onCreatePost = navigator::openCreatePost)
        }
        entry<Profile> {
            ProfileRoute(
                onSignOut = onSignOut,
                onOpenEdit = navigator::openEditProfile
            )
        }
        entry<CreatePost> {
            CreatePostRoute(
                onBack = navigator::goBack,
                onPostCreated = navigator::closeCreatePost
            )
        }
        entry<EditProfile> {
            EditProfileRoute(
                onBack = navigator::goBack,
                onProfileSaved = navigator::closeEditProfile
            )
        }
    }
    val entries = navigationState.toDecoratedEntries(entryProvider)

    NavigationLayout(
        entries = entries,
        selectedDestination = navigationState.topLevelRoute,
        showBottomBar = navigationState.showBottomBar,
        onFeedClick = { navigator.selectTopLevelRoute(Feed) },
        onProfileClick = { navigator.selectTopLevelRoute(Profile) },
        onBack = navigator::goBack,
        snackbarHost = snackbarHost,
        modifier = modifier
    )
}
