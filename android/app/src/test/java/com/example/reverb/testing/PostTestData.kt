package com.example.reverb.testing

import com.example.reverb.data.model.Post
import kotlin.time.Instant

val helloPost = Post(
    id = "1",
    authorId = "a",
    username = "sam",
    createdAt = Instant.parse("2026-01-01T00:00:00Z"),
    body = "hello",
    likes = 0
)
