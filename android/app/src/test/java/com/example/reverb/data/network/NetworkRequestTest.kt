package com.example.reverb.data.network

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class NetworkRequestTest {
    @Test
    fun `IO failures are reported as connectivity failures`() = runTest {
        val exception = assertFailsWith<DataAccessException> {
            networkRequest { throw IOException("offline") }
        }

        assertEquals(DataAccessFailure.Connectivity, exception.failure)
    }

    @Test
    fun `cancellation is propagated`() = runTest {
        val cancellation = CancellationException("cancelled")

        val caught = assertFailsWith<CancellationException> {
            networkRequest { throw cancellation }
        }

        assertSame(cancellation, caught)
    }

    @Test
    fun `unexpected exceptions are propagated`() = runTest {
        val failure = IllegalStateException("bug")

        val caught = assertFailsWith<IllegalStateException> {
            networkRequest { throw failure }
        }

        assertSame(failure, caught)
    }
}
