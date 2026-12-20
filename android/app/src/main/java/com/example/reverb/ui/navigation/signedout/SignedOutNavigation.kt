package com.example.reverb.ui.navigation.signedout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.reverb.ui.auth.signin.SignInRoute
import com.example.reverb.ui.auth.signup.SignUpRoute

@Composable
fun SignedOutNavigation(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(SignIn)
    val navigator = remember(backStack) { Navigator(backStack) }

    NavDisplay(
        backStack = backStack,
        onBack = navigator::goBack,
        modifier = modifier,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(
                viewModelStoreOwner = rememberViewModelStoreOwner()
            )
        ),
        entryProvider = entryProvider {
            entry<SignIn> {
                SignInRoute(onOpenSignUp = navigator::openSignUp)
            }
            entry<SignUp> {
                SignUpRoute(onBack = navigator::goBack)
            }
        }
    )
}
