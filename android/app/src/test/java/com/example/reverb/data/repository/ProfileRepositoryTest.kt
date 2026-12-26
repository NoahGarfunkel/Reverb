package com.example.reverb.data.repository

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import com.example.reverb.testing.MainDispatcherExtension
import io.ktor.client.HttpClient
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@ExtendWith(MainDispatcherExtension::class)
class ProfileRepositoryTest {
    private fun profile(name: String) =
        """{"username":"sam","postCount":1,"displayName":"$name","bio":""}"""

    @Test
    fun `successful save cancels delayed read and publishes saved profile without another read`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var reads = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                val body = if (request.method == HttpMethod.Put) {
                    profile("saved")
                } else {
                    reads++
                    started.complete(Unit)
                    withContext(NonCancellable) { release.await() }
                    profile("old")
                }
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = ProfileRepository(client)
            val read = async { repository.refreshAuthenticatedUserProfile() }
            started.await()
            repository.updateAuthenticatedUserProfile("saved", "")
            assertEquals("saved", repository.profile.value?.displayName)
            release.complete(Unit)
            read.join()
            assertTrue(read.isCancelled)
            assertEquals("saved", repository.profile.value?.displayName)
            assertEquals(1, reads)
        } finally {
            client.close()
        }
    }

    @Test
    fun `newer profile refresh cancels previous refresh`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        var reads = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler {
                val body = if (++reads == 1) {
                    started.complete(Unit)
                    withContext(NonCancellable) { release.await() }
                    profile("old")
                } else profile("new")
                respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = ProfileRepository(client)
            val older = async { repository.refreshAuthenticatedUserProfile() }
            started.await()
            assertEquals("new", repository.refreshAuthenticatedUserProfile().displayName)
            release.complete(Unit)
            older.join()
            assertTrue(older.isCancelled)
            assertEquals("new", repository.profile.value?.displayName)
        } finally {
            client.close()
        }
    }

    @Test
    fun `failed save leaves active profile refresh running`() = runTest {
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                if (request.method == HttpMethod.Put) {
                    respond("", HttpStatusCode.InternalServerError)
                } else {
                    started.complete(Unit)
                    release.await()
                    respond(profile("loaded"), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            }
        }) {
            install(ContentNegotiation) { json() }
            defaultRequest { url("https://example.test/") }
            expectSuccess = true
        }
        try {
            val repository = ProfileRepository(client)
            val read = async { repository.refreshAuthenticatedUserProfile() }
            started.await()
            val exception = assertFailsWith<DataAccessException> {
                repository.updateAuthenticatedUserProfile("saved", "")
            }
            assertEquals(DataAccessFailure.OutcomeUnknown, exception.failure)
            release.complete(Unit)
            assertEquals("loaded", read.await().displayName)
        } finally {
            client.close()
        }
    }
}
