package com.example.reverb.ui.navigation.signedout

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

internal class Navigator(private val backStack: NavBackStack<NavKey>) {
    fun goBack() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    fun openSignUp() {
        if (backStack.lastOrNull() == SignIn) {
            backStack.add(SignUp)
        }
    }
}
