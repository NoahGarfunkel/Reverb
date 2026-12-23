package com.example.reverb.data.network

import com.example.reverb.data.storage.TokenStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.ktor.client.HttpClient
import io.mockk.mockk
import org.junit.jupiter.api.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class ReverbApiModuleTest {
    @Test
    fun `client is shared within a graph but not between graphs`() {
        val factory = createGraphFactory<TestGraph.Factory>()
        val tokenStore = mockk<TokenStore>()
        val tokenRefresher = mockk<TokenRefresher>()
        val first = factory.create(tokenStore, tokenRefresher)
        val second = factory.create(tokenStore, tokenRefresher)
        val firstClient = first.client
        val secondClient = second.client
        try {
            assertSame(firstClient, first.client)
            assertNotSame(firstClient, secondClient)
        } finally {
            firstClient.close()
            secondClient.close()
        }
    }

    @DependencyGraph(AppScope::class)
    interface TestGraph : ViewModelGraph {
        val client: HttpClient

        @DependencyGraph.Factory
        fun interface Factory {
            fun create(
                @Provides tokenStore: TokenStore,
                @Provides tokenRefresher: TokenRefresher
            ): TestGraph
        }
    }
}
