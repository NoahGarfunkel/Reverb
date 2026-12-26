package com.example.reverb.data.network

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.data.model.Post
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.get
import io.ktor.http.BadContentTypeFormatException
import io.ktor.serialization.ContentConvertException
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
    fun `response conversion failures fall back to general`() = runTest {
        val exception = assertFailsWith<DataAccessException> {
            networkRequest { throw ContentConvertException("invalid response") }
        }

        assertEquals(DataAccessFailure.General, exception.failure)
    }

    @Test
    fun `server responses are unknown while other response exceptions fall back to general`() = runTest {
        val client = HttpClient(MockEngine { respond("") })
        try {
            val response = client.get("https://example.test/")
            val cases = listOf(
                ServerResponseException(response, "") to DataAccessFailure.OutcomeUnknown,
                ClientRequestException(response, "") to DataAccessFailure.General,
                ResponseException(response, "") to DataAccessFailure.General
            )
            for ((failure, expected) in cases) {
                val exception = assertFailsWith<DataAccessException> {
                    networkRequest { throw failure }
                }
                assertEquals(expected, exception.failure)
            }
        } finally {
            client.close()
        }
    }

    @Test
    fun `invalid response content type falls back to general`() = runTest {
        val exception = assertFailsWith<DataAccessException> {
            networkRequest { throw BadContentTypeFormatException("invalid") }
        }
        assertEquals(DataAccessFailure.General, exception.failure)
    }

    @Test
    fun `missing response transformation falls back to general`() = runTest {
        val client = HttpClient(MockEngine { respond("not a post") })
        try {
            val exception = assertFailsWith<DataAccessException> {
                networkRequest { client.get("https://example.test/").body<Post>() }
            }
            assertEquals(DataAccessFailure.General, exception.failure)
        } finally {
            client.close()
        }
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
