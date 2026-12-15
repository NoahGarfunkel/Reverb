package com.example.reverb.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.preview.previewPosts
import com.example.reverb.ui.theme.ReverbTheme
import com.example.reverb.ui.feed.FeedUiState
import com.example.reverb.ui.feed.FeedViewModel

@Composable
fun FeedRoute(onCreatePost: () -> Unit) {
    val viewModel: FeedViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FeedScreen(
        uiState = uiState,
        onRefresh = viewModel::loadPosts,
        onErrorSnackbarFinished = viewModel::clearError,
        onCreatePost = onCreatePost
    )
}

@Composable
private fun FeedScreen(
    uiState: FeedUiState,
    onRefresh: () -> Unit,
    onErrorSnackbarFinished: () -> Unit,
    onCreatePost: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.posts) { post ->
                    PostCard(post.username, post.createdAt, post.body, post.likes)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FeedScreenPreview() {
    ReverbTheme {
        FeedScreen(
            uiState = FeedUiState(posts = previewPosts()),
            onRefresh = {},
            onErrorSnackbarFinished = {},
            onCreatePost = {}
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
            onErrorSnackbarFinished = {},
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
            onErrorSnackbarFinished = {},
            onCreatePost = {}
        )
    }
}
