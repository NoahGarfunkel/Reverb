package com.example.reverb.ui.preview

import com.example.reverb.data.model.Post
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

fun previewPosts(
    firstUsername: String = "noah",
    secondUsername: String = "ace"
): List<Post> {
    val now = Clock.System.now()
    return listOf(
        Post(
            id = "1",
            authorId = firstUsername,
            username = firstUsername,
            createdAt = now - 5.minutes,
            body = "Just shipped the first version of the feed.",
            likes = 12
        ),
        Post(
            id = "2",
            authorId = secondUsername,
            username = secondUsername,
            createdAt = now - 3.hours,
            body = "Learning Compose one preview at a time.",
            likes = 4
        )
    )
}
