package com.example.reverb.ui.navigation.signedin

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Feed : NavKey

@Serializable
data object Profile : NavKey

@Serializable
data object CreatePost : NavKey

@Serializable
data object EditProfile : NavKey