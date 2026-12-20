package com.example.reverb.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val username: String,
    val postCount: Int,
    val displayName: String,
    val bio: String
)
