package com.example.reverb.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.example.reverb.data.model.Post
import com.example.reverb.data.model.Profile
import com.example.reverb.ui.navigation.signedin.NavigationLayout
import com.example.reverb.ui.navigation.signedin.Profile as ProfileDestination
import com.example.reverb.ui.preview.previewPosts
import com.example.reverb.ui.theme.ContentMaxWidth
import com.example.reverb.ui.theme.ReverbTheme

@Composable
fun ProfileRoute(
    onSignOut: () -> Unit,
    onOpenEdit: () -> Unit
) {
    val viewModel: ProfileViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProfileScreen(
        uiState = uiState,
        onRefresh = viewModel::loadProfile,
        onOpenEdit = onOpenEdit,
        onErrorSnackbarFinished = viewModel::clearError,
        onSignOut = onSignOut
    )
}

@Composable
private fun ProfileScreen(
    uiState: ProfileUiState,
    onRefresh: () -> Unit,
    onOpenEdit: () -> Unit,
    onErrorSnackbarFinished: () -> Unit,
    onSignOut: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val profile = uiState.profile

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            onErrorSnackbarFinished()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ProfileOverflowMenu(onSignOut = onSignOut)
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp)
                        )
                        if (profile != null) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                            Text("@${profile.username}", style = MaterialTheme.typography.bodyMedium)
                            if (profile.bio.isNotBlank()) {
                                Text(profile.bio)
                            }
                        }
                        HorizontalDivider()
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (profile != null) {
                                Text("${profile.postCount} posts")
                            }
                            Text("9999 followers")
                            Text("9999 following")
                        }
                        Button(onClick = onOpenEdit) {
                            Text("Edit profile")
                        }
                    }
                }

                items(uiState.posts, key = { it.id }) { post ->
                    ProfilePost(post)
                }
            }
        }
    }
}

@Composable
private fun ProfileOverflowMenu(onSignOut: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Box {
            IconButton(onClick = { expanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "More options")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Sign out") },
                    onClick = {
                        expanded = false
                        onSignOut()
                    }
                )
            }
        }
    }
}

@Composable
private fun ProfilePost(post: Post) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            post.body, modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Default", showBackground = true)
@Preview(name = "Wider", showBackground = true, widthDp = 731, heightDp = 600)
@Preview(
    name = "Narrow, large text",
    showBackground = true,
    widthDp = 320,
    heightDp = 600,
    fontScale = 2f
)
@Composable
private fun ProfileScreenPreview() {
    ReverbTheme {
        NavigationLayout(
            entries = listOf(NavEntry<NavKey>(ProfileDestination) {
                ProfileScreen(
                    uiState = ProfileUiState(
                        profile = Profile(
                            username = "acegickmo",
                            postCount = 2,
                            displayName = "Ace",
                            bio = "Hello!"
                        ),
                        posts = previewPosts(firstUsername = "acegickmo", secondUsername = "acegickmo")
                    ),
                    onRefresh = {},
                    onOpenEdit = {},
                    onErrorSnackbarFinished = {},
                    onSignOut = {}
                )
            }),
            selectedDestination = ProfileDestination,
            showBottomBar = true,
            onFeedClick = {},
            onProfileClick = {},
            onBack = {},
            snackbarHost = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenEmptyPreview() {
    ReverbTheme {
        ProfileScreen(
            uiState = ProfileUiState(
                profile = Profile(username = "acegickmo", postCount = 0, displayName = "acegickmo", bio = "")
            ),
            onRefresh = {},
            onOpenEdit = {},
            onErrorSnackbarFinished = {},
            onSignOut = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenLoadingPreview() {
    ReverbTheme {
        ProfileScreen(
            uiState = ProfileUiState(isProfileLoading = true),
            onRefresh = {},
            onOpenEdit = {},
            onErrorSnackbarFinished = {},
            onSignOut = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenLoadErrorPreview() {
    ReverbTheme {
        Box(Modifier.fillMaxSize()) {
            ProfileScreen(
                uiState = ProfileUiState(),
                onRefresh = {},
                onOpenEdit = {},
                onErrorSnackbarFinished = {},
                onSignOut = {}
            )
            // Render directly so the preview does not depend on transient snackbar timing.
            Snackbar(
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
                dismissAction = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss")
                    }
                }
            ) {
                Text("We couldn’t load your profile. Pull down to try again.")
            }
        }
    }
}
