package com.example.reverb.data.model

import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class Post(
    val id: String,
    val authorId: String,
    val username: String,
    val createdAt: Instant,
    val body: String,
    val likes: Int
)
