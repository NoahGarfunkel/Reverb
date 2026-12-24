package com.example.reverb.data.network

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.reverb.data.model.TokenPair
import com.example.reverb.data.storage.TokenStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.RefreshTokensParams
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class KtorBearerTokenRefresherTest {
    @Test
    fun `refresh uses and replaces the callback token pair`() = runTest {
        verifyCallbackSnapshot(HttpStatusCode.OK)
    }

    @Test
    fun `refresh rejection clears the callback token pair`() = runTest {
        verifyCallbackSnapshot(HttpStatusCode.Unauthorized)
    }

    @Test
    fun `non-401 refresh failure propagates without clearing credentials`() = runTest {
        val tokenStore = TokenStore(InMemoryPreferences())
        val tokens = TokenPair("access", "refresh")
        tokenStore.saveSessionCredentials("session", tokens)
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                if (request.url.encodedPath.endsWith("/auth/refresh")) {
                    respond("", HttpStatusCode.Forbidden)
                } else {
                    respond("", HttpStatusCode.Unauthorized)
                }
            }
        }) {
            configureApi()
        }
        try {
            val failedResponse = client.get("posts") { expectSuccess = false }
            val params = RefreshTokensParams(client, failedResponse, BearerTokens("access", "refresh"))

            val failure = assertFailsWith<ClientRequestException> {
                KtorBearerTokenRefresher(tokenStore).refresh("session", params)
            }

            assertEquals(HttpStatusCode.Forbidden, failure.response.status)
            assertEquals("session", tokenStore.storedSessionId.first())
            assertEquals(tokens, tokenStore.getSessionTokens("session"))
        } finally {
            client.close()
        }
    }

    private suspend fun TestScope.verifyCallbackSnapshot(refreshStatus: HttpStatusCode) {
        val tokenStore = TokenStore(InMemoryPreferences())
        tokenStore.saveSessionCredentials("session", TokenPair("access", "refresh"))
        var refreshRequests = 0
        val client = HttpClient(MockEngine.config {
            dispatcher = StandardTestDispatcher(testScheduler)
            addHandler { request ->
                if (request.url.encodedPath.endsWith("/auth/refresh")) {
                    refreshRequests++
                    assertEquals("""{"refreshToken":"refresh"}""", (request.body as TextContent).text)
                    respond(
                        """{"tokenType":"Bearer","accessToken":"new","expiresIn":3600,"refreshToken":"new-refresh"}""",
                        refreshStatus,
                        headersOf(HttpHeaders.ContentType, "application/json")
                    )
                } else {
                    respond("", HttpStatusCode.Unauthorized)
                }
            }
        }) {
            configureApi()
        }
        try {
            val failedResponse = client.get("posts") {
                header(HttpHeaders.Authorization, "Bearer access")
                expectSuccess = false
            }
            val params = RefreshTokensParams(client, failedResponse, BearerTokens("access", "refresh"))

            val result = KtorBearerTokenRefresher(tokenStore).refresh("session", params)

            assertEquals(1, refreshRequests)
            if (refreshStatus == HttpStatusCode.OK) {
                assertEquals("new", result?.accessToken)
                assertEquals("new-refresh", result?.refreshToken)
                assertEquals(TokenPair("new", "new-refresh"), tokenStore.getSessionTokens("session"))
            } else {
                assertNull(result)
                assertNull(tokenStore.storedSessionId.first())
                assertNull(tokenStore.getSessionTokens("session"))
            }
        } finally {
            client.close()
        }
    }

    private class InMemoryPreferences : DataStore<Preferences> {
        private val state = MutableStateFlow<Preferences>(emptyPreferences())
        override val data = state.asStateFlow()

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(state.value).also { state.value = it }
    }
}
