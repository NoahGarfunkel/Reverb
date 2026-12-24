package com.example.reverb.data.session

import com.example.reverb.data.network.SessionApiClientFactory
import com.example.reverb.data.storage.TokenStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class ActiveSession(val id: String, val graph: SessionGraph)

@Inject
@SingleIn(AppScope::class)
class SessionGraphOwner(
    private val tokenStore: TokenStore,
    private val sessionGraphFactory: SessionGraph.Factory,
    private val sessionClientFactory: SessionApiClientFactory
) {
    val activeSession: Flow<ActiveSession?> = flow {
        var currentSession: ActiveSession? = null
        try {
            tokenStore.storedSessionId.collect { sessionId ->
                currentSession?.graph?.cancelAndCloseClient()
                currentSession = sessionId?.let(::createSession)
                emit(currentSession)
            }
        } finally {
            currentSession?.graph?.cancelAndCloseClient()
        }
    }

    private fun createSession(sessionId: String): ActiveSession {
        val client = sessionClientFactory.create(sessionId)
        val graph = try {
            sessionGraphFactory.create(client)
        } catch (exception: Throwable) {
            client.use { it.coroutineContext.cancel() }
            throw exception
        }
        return ActiveSession(sessionId, graph)
    }
}
