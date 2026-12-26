package com.example.reverb.ui.navigation.signedin

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import com.example.reverb.ui.components.SnackbarQueue
import com.example.reverb.ui.createpost.CreatePostRoute
import com.example.reverb.ui.feed.FeedRoute
import com.example.reverb.ui.profile.EditProfileRoute
import com.example.reverb.ui.profile.ProfileRoute

@Composable
internal fun SignedInNavigation(
    onSignOut: () -> Unit,
    snackbarQueue: SnackbarQueue,
    modifier: Modifier = Modifier
) {
    val navigationState = rememberNavigationState()
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentMessage = snackbarQueue.current

    LaunchedEffect(currentMessage) {
        if (currentMessage != null) {
            snackbarHostState.showSnackbar(
                message = currentMessage.text,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            snackbarQueue.acknowledge(currentMessage)
        }
    }

    val entryProvider = entryProvider {
        entry<Feed> {
            FeedRoute(onCreatePost = navigator::openCreatePost, onShowMessage = snackbarQueue::enqueue)
        }
        entry<Profile> {
            ProfileRoute(
                onSignOut = onSignOut,
                onOpenEdit = navigator::openEditProfile,
                onShowMessage = snackbarQueue::enqueue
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

    NavigationScaffold(
        entries = entries,
        selectedDestination = navigationState.topLevelRoute,
        showBottomBar = navigationState.showBottomBar,
        snackbarHostState = snackbarHostState,
        onFeedClick = { navigator.selectTopLevelRoute(Feed) },
        onProfileClick = { navigator.selectTopLevelRoute(Profile) },
        onBack = navigator::goBack,
        modifier = modifier
    )
}
