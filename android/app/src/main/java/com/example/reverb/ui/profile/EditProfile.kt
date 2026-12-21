package com.example.reverb.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.reverb.ui.components.BackHeader
import com.example.reverb.ui.components.ErrorMessage
import com.example.reverb.ui.components.SubmitButton
import com.example.reverb.ui.theme.ReverbTheme

@Composable
fun EditProfileRoute(onBack: () -> Unit, onProfileSaved: () -> Unit) {
    val viewModel: EditProfileViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.isSaving || uiState.isSaved) {}
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onProfileSaved()
    }

    EditProfileScreen(
        displayName = viewModel.displayName,
        bio = viewModel.bio,
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::loadProfile,
        onSave = viewModel::saveProfile
    )
}

@Composable
private fun EditProfileScreen(
    displayName: TextFieldState,
    bio: TextFieldState,
    uiState: EditProfileUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BackHeader(
            title = "Edit profile",
            onBack = onBack,
            backEnabled = !uiState.isSaving && !uiState.isSaved
        )
        when {
            uiState.isLoading -> CircularProgressIndicator()
            !uiState.isProfileLoaded -> {
                ErrorMessage(uiState.errorMessage)
                Button(onClick = onRetry) { Text("Retry") }
            }
            else -> {
                OutlinedTextField(
                    state = displayName,
                    label = { Text("Display name") },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    state = bio,
                    label = { Text("Bio") },
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth()
                )
                ErrorMessage(uiState.errorMessage)
                SubmitButton(
                    label = "Save",
                    isLoading = uiState.isSaving,
                    enabled = !uiState.isSaved && displayName.text.isNotBlank(),
                    onClick = onSave
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenPreview() {
    EditProfileScreenPreviewContent(
        EditProfileUiState(isProfileLoaded = true), displayName = "Ace", bio = "Hello!"
    )
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenEmptyNamePreview() {
    EditProfileScreenPreviewContent(EditProfileUiState(isProfileLoaded = true))
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenSavingPreview() {
    EditProfileScreenPreviewContent(
        EditProfileUiState(isProfileLoaded = true, isSaving = true), displayName = "Ace", bio = "Hello!"
    )
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenSaveErrorPreview() {
    EditProfileScreenPreviewContent(
        EditProfileUiState(
            isProfileLoaded = true,
            errorMessage = "We couldn’t save your profile. Try again."
        ), displayName = "Ace", bio = "Hello!"
    )
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenLoadingPreview() {
    EditProfileScreenPreviewContent(EditProfileUiState(isLoading = true))
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenLoadErrorPreview() {
    EditProfileScreenPreviewContent(
        EditProfileUiState(errorMessage = "We couldn’t load your profile. Try again.")
    )
}

@Composable
private fun EditProfileScreenPreviewContent(
    uiState: EditProfileUiState,
    displayName: String = "",
    bio: String = ""
) {
    ReverbTheme {
        EditProfileScreen(
            displayName = rememberTextFieldState(displayName),
            bio = rememberTextFieldState(bio),
            uiState = uiState,
            onBack = {},
            onRetry = {},
            onSave = {}
        )
    }
}
