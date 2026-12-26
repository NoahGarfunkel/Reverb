package com.example.reverb.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.example.reverb.ui.navigation.signedin.Feed
import com.example.reverb.ui.navigation.signedin.NavigationScaffold
import com.example.reverb.ui.preview.previewPosts
import com.example.reverb.ui.theme.ContentMaxWidth
import com.example.reverb.ui.theme.ReverbTheme
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun FeedRoute(onCreatePost: () -> Unit, onShowMessage: (String) -> Unit) {
    val viewModel: FeedViewModel = metroViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { message ->
            onShowMessage(message)
            viewModel.clearError()
        }
    }

    FeedScreen(
        uiState = uiState,
        onRefresh = viewModel::loadPosts,
        onCreatePost = onCreatePost
    )
}

@Composable
private fun FeedScreen(
    uiState: FeedUiState,
    onRefresh: () -> Unit,
    onCreatePost: () -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onCreatePost) {
                Icon(Icons.Default.Add, contentDescription = "Create post")
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            val floatingActionButtonScrollClearance = 88.dp
            LazyColumn(
                modifier = Modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 16.dp,
                    end = 16.dp,
                    bottom = floatingActionButtonScrollClearance
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.posts, key = { it.id }) { post ->
                    PostCard(post.username, post.createdAt, post.body, post.likes)
                }
            }
        }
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
private fun FeedScreenPreview() {
    ReverbTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        NavigationScaffold(
            entries = listOf(NavEntry<NavKey>(Feed) {
                FeedScreen(
                    uiState = FeedUiState(posts = previewPosts()),
                    onRefresh = {},
                    onCreatePost = {}
                )
            }),
            selectedDestination = Feed,
            showBottomBar = true,
            snackbarHostState = snackbarHostState,
            onFeedClick = {},
            onProfileClick = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FeedScreenLoadingPreview() {
    ReverbTheme {
        FeedScreen(
            uiState = FeedUiState(isLoading = true),
            onRefresh = {},
            onCreatePost = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FeedScreenErrorPreview() {
    ReverbTheme {
        FeedScreen(
            uiState = FeedUiState(
                posts = previewPosts(),
                errorMessage = "Couldn’t load posts. Pull down to try again."
            ),
            onRefresh = {},
            onCreatePost = {}
        )
    }
}
