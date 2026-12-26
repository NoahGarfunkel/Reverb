package com.example.reverb.ui.components

import androidx.compose.runtime.saveable.SaverScope
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SnackbarQueueTest {
    @Test
    fun `duplicates are suppressed while visible or pending and allowed after acknowledgement`() {
        val queue = SnackbarQueue()
        queue.enqueue("First")
        queue.enqueue("First")
        queue.enqueue("Second")
        queue.enqueue("Second")
        val first = assertNotNull(queue.current)

        queue.acknowledge(first)
        val second = assertNotNull(queue.current)
        assertEquals("Second", second.text)
        assertNotEquals(first.id, second.id)
        queue.enqueue("First")
        queue.acknowledge(first)
        assertEquals(second, queue.current)
        queue.acknowledge(second)
        val repeated = assertNotNull(queue.current)
        assertEquals("First", repeated.text)
        assertNotEquals(first.id, repeated.id)
        queue.acknowledge(repeated)
        assertNull(queue.current)
    }

    @Test
    fun `save and restore retains order and distinct identity`() {
        val queue = SnackbarQueue()
        queue.enqueue("Consumed")
        queue.acknowledge(assertNotNull(queue.current))
        queue.enqueue("First")
        queue.enqueue("Last")
        val scope = SaverScope { true }
        val saved = with(SnackbarQueue.Saver) { scope.save(queue) }
        val restored = assertNotNull(SnackbarQueue.Saver.restore(assertNotNull(saved)))

        val first = assertNotNull(restored.current)
        assertEquals("First", first.text)
        restored.acknowledge(first)
        val second = assertNotNull(restored.current)
        assertEquals("Last", second.text)
        assertNotEquals(first.id, second.id)
        restored.enqueue("New")
        restored.acknowledge(second)
        assertEquals("New", assertNotNull(restored.current).text)
        assertNotEquals(second.id, assertNotNull(restored.current).id)
    }
}
