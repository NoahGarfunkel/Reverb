package com.example.reverb.data.network

import com.example.reverb.data.repository.AuthRepository
import com.example.reverb.data.session.SessionGraphOwner
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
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
        val first = factory.create(mockk(), mockk())
        val second = factory.create(mockk(), mockk())
        val firstClient = first.consumer.client
        val secondClient = second.consumer.client
        try {
            assertSame(firstClient, first.consumer.client)
            assertNotSame(firstClient, secondClient)
        } finally {
            firstClient.close()
            secondClient.close()
        }
    }

    @DependencyGraph(AppScope::class)
    interface TestGraph : ViewModelGraph {
        val consumer: ClientConsumer

        @DependencyGraph.Factory
        fun interface Factory {
            fun create(
                @Provides authRepository: AuthRepository,
                @Provides sessionGraphOwner: SessionGraphOwner
            ): TestGraph
        }

        @Inject
        class ClientConsumer(val client: HttpClient)
    }
}
