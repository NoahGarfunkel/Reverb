package com.example.reverb.ui.navigation.signedin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer

internal class NavigationState(
    val feedBackStack: NavBackStack<NavKey>,
    val profileBackStack: NavBackStack<NavKey>,
    topLevelRoute: MutableState<NavKey>
) {
    var topLevelRoute by topLevelRoute
    val showBottomBar: Boolean
        get() = when (topLevelRoute) {
            Feed -> feedBackStack.lastOrNull() == Feed
            Profile -> profileBackStack.lastOrNull() == Profile
            else -> error("Unknown top-level route: $topLevelRoute")
        }

    @Composable
    fun toDecoratedEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        val feedEntries = rememberDecoratedNavEntries(
            backStack = feedBackStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(
                    viewModelStoreOwner = rememberViewModelStoreOwner()
                )
            ),
            entryProvider = entryProvider
        )
        val profileEntries = rememberDecoratedNavEntries(
            backStack = profileBackStack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(
                    viewModelStoreOwner = rememberViewModelStoreOwner()
                )
            ),
            entryProvider = entryProvider
        )
        return when (topLevelRoute) {
            Feed -> feedEntries
            Profile -> feedEntries + profileEntries
            else -> error("Unknown top-level route: $topLevelRoute")
        }
    }
}

@Composable
internal fun rememberNavigationState(): NavigationState {
    val feedBackStack = rememberNavBackStack(Feed)
    val profileBackStack = rememberNavBackStack(Profile)
    val topLevelRoute = rememberSerializable(stateSerializer = NavKeySerializer()) {
        mutableStateOf<NavKey>(Feed)
    }
    return remember(feedBackStack, profileBackStack, topLevelRoute) {
        NavigationState(feedBackStack, profileBackStack, topLevelRoute)
    }
}
