package com.example.reverb.ui.createpost

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.components.BackHeader
import com.example.reverb.ui.components.ErrorMessage
import com.example.reverb.ui.components.SubmitButton
import com.example.reverb.ui.theme.FormContentMaxWidth
import com.example.reverb.ui.theme.ReverbTheme
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel

@Composable
fun CreatePostRoute(onBack: () -> Unit, onPostCreated: () -> Unit) {
    val viewModel: CreatePostViewModel = assistedMetroViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.isLoading || uiState.postCreated) {}
    LaunchedEffect(uiState.postCreated) {
        if (uiState.postCreated) onPostCreated()
    }

    CreatePostScreen(viewModel.body, uiState, onBack, viewModel::createPost)
}

@Composable
private fun CreatePostScreen(
    body: TextFieldState,
    uiState: CreatePostUiState,
    onBack: () -> Unit,
    onCreatePost: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally)
            .widthIn(max = FormContentMaxWidth).fillMaxWidth().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BackHeader(
            title = "Create post",
            onBack = onBack,
            backEnabled = !uiState.isLoading && !uiState.postCreated
        )
        OutlinedTextField(
            state = body,
            enabled = !uiState.isLoading,
            placeholder = { Text("Write something to post.") },
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Post" }
        )
        ErrorMessage(uiState.errorMessage)
        SubmitButton(
            label = "Post",
            isLoading = uiState.isLoading,
            enabled = !uiState.postCreated && body.text.isNotBlank(),
            onClick = onCreatePost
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
private fun CreatePostScreenPreview() {
    ReverbTheme {
        CreatePostScreen(
            body = rememberTextFieldState(),
            uiState = CreatePostUiState(),
            onBack = {},
            onCreatePost = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreatePostScreenLoadingPreview() {
    ReverbTheme {
        CreatePostScreen(
            body = rememberTextFieldState("Hello!"),
            uiState = CreatePostUiState(isLoading = true),
            onBack = {},
            onCreatePost = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CreatePostScreenErrorPreview() {
    ReverbTheme {
        CreatePostScreen(
            body = rememberTextFieldState("Hello!"),
            uiState = CreatePostUiState(errorMessage = "We couldn’t create your post. Please try again."),
            onBack = {},
            onCreatePost = {}
        )
    }
}
