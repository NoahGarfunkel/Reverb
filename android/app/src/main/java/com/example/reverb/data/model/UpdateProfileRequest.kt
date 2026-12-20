package com.example.reverb.data.model

import kotlinx.serialization.Serializable

@Serializable
data class UpdateProfileRequest(
    val displayName: String,
    val bio: String
)
