package com.example.reverb.ui.navigation.signedin

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class NavigatorTest {
    @Test
    fun `closing create post returns to feed and does not pop it again`() {
        val state = NavigationState(
            feedBackStack = NavBackStack<NavKey>(Feed, CreatePost),
            profileBackStack = NavBackStack<NavKey>(Profile),
            topLevelRoute = mutableStateOf(Feed)
        )
        val navigator = Navigator(state)

        navigator.closeCreatePost()
        assertEquals(listOf(Feed), state.feedBackStack.toList())

        navigator.closeCreatePost()
        assertEquals(listOf(Feed), state.feedBackStack.toList())
    }
}
