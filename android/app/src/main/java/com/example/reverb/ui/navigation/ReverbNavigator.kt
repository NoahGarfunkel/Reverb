package com.example.reverb.ui.navigation

import androidx.navigation3.runtime.NavKey

internal class ReverbNavigator(private val state: ReverbNavigationState) {
    fun selectTopLevelRoute(route: NavKey) {
        require(route == Feed || route == Profile) { "Unknown top-level route: $route" }
        state.topLevelRoute = route
    }

    fun openCreatePost() {
        if (state.feedBackStack.lastOrNull() == Feed) state.feedBackStack.add(CreatePost)
    }

    fun closeCreatePost() {
        if (state.feedBackStack.lastOrNull() == CreatePost) state.feedBackStack.removeLastOrNull()
    }

    fun goBack() {
        when (state.topLevelRoute) {
            Feed -> {
                if (state.feedBackStack.size > 1) state.feedBackStack.removeLastOrNull()
            }
            Profile -> {
                if (state.profileBackStack.size > 1) state.profileBackStack.removeLastOrNull()
                else selectTopLevelRoute(Feed)
            }
            else -> error("Unknown top-level route: ${state.topLevelRoute}")
        }
    }
}
