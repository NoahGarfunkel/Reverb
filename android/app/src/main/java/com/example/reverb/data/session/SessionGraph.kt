package com.example.reverb.data.session

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.GraphExtension
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import io.ktor.client.HttpClient
import kotlinx.coroutines.cancel
import kotlin.reflect.KClass

object SessionScope

@GraphExtension(SessionScope::class)
interface SessionGraph {
    val sessionViewModelFactory: SessionViewModelFactory
    val client: HttpClient
    fun cancelAndCloseClient() {
        client.use { client ->
            client.coroutineContext.cancel()
        }
    }

    @GraphExtension.Factory
    fun interface Factory {
        fun create(@Provides client: HttpClient): SessionGraph
    }
}

@Inject
@SingleIn(SessionScope::class)
class SessionViewModelFactory(
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>,
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>
) : MetroViewModelFactory()
