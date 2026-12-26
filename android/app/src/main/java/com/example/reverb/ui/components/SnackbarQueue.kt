package com.example.reverb.ui.components

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver

internal data class SnackbarMessage(val id: Long, val text: String)

internal class SnackbarQueue {
    private var nextId = 0L
    private val pending = mutableStateListOf<SnackbarMessage>()
    val current: SnackbarMessage?
        get() = pending.firstOrNull()

    fun enqueue(message: String) {
        if (pending.none { it.text == message }) {
            pending.add(SnackbarMessage(nextId++, message))
        }
    }

    fun acknowledge(message: SnackbarMessage) {
        if (pending.firstOrNull()?.id == message.id) {
            pending.removeAt(0)
        }
    }

    companion object {
        val Saver = listSaver<SnackbarQueue, String>(
            save = { queue -> queue.pending.map { it.text } },
            restore = { messages -> SnackbarQueue().apply { messages.forEach(::enqueue) } }
        )
    }
}
