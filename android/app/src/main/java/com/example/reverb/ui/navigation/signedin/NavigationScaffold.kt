package com.example.reverb.ui.navigation.signedin

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay

@Composable
internal fun NavigationScaffold(
    entries: List<NavEntry<NavKey>>,
    selectedDestination: NavKey,
    showBottomBar: Boolean,
    snackbarHostState: SnackbarHostState,
    onFeedClick: () -> Unit,
    onProfileClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBottomBar(
                    selectedDestination = selectedDestination,
                    onFeedClick = onFeedClick,
                    onProfileClick = onProfileClick
                )
            }
        }
    ) { innerPadding ->
        NavDisplay(
            entries = entries,
            onBack = onBack,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
private fun NavigationBottomBar(
    selectedDestination: NavKey,
    onFeedClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = selectedDestination == Feed,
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
            selected = selectedDestination == Profile,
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
