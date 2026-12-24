package com.example.reverb.ui

import android.os.Bundle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import com.example.reverb.data.repository.AuthRepository
import com.example.reverb.data.session.SessionGraph
import com.example.reverb.data.session.SessionGraphOwner
import com.example.reverb.testing.MainDispatcherExtension
import com.example.reverb.ui.auth.signin.SignInViewModel
import com.example.reverb.ui.auth.signup.SignUpViewModel
import com.example.reverb.ui.createpost.CreatePostViewModel
import com.example.reverb.ui.feed.FeedViewModel
import com.example.reverb.ui.profile.EditProfileViewModel
import com.example.reverb.ui.profile.ProfileViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import io.ktor.client.HttpClient
import io.ktor.client.engine.config
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertTrue
import kotlin.test.assertEquals

@ExtendWith(MainDispatcherExtension::class)
class AppViewModelFactoryTest {
    private lateinit var owner: TestOwner
    private lateinit var appViewModelProvider: ViewModelProvider
    private lateinit var sessionViewModelProvider: ViewModelProvider
    private lateinit var sessionGraph: SessionGraph

    @BeforeEach
    fun setUp() {
        mockkConstructor(Bundle::class)
        every { anyConstructed<Bundle>().containsKey(any()) } returns false
        val auth = mockk<AuthRepository>()
        val sessionGraphOwner = mockk<SessionGraphOwner>()
        every { sessionGraphOwner.activeSession } returns emptyFlow()
        val graph = createGraphFactory<TestGraph.Factory>().create(auth, sessionGraphOwner)
        val factory = graph.metroViewModelFactory
        sessionGraph = graph.sessionGraphFactory.create(profileClient())
        owner = TestOwner()
        appViewModelProvider = owner.provider(factory)
        sessionViewModelProvider = owner.provider(sessionGraph.sessionViewModelFactory)
    }

    @AfterEach
    fun tearDown() {
        if (::owner.isInitialized) owner.viewModelStore.clear()
        if (::sessionGraph.isInitialized) sessionGraph.cancelAndCloseClient()
        unmockkConstructor(Bundle::class)
    }

    @Test
    fun `factory creates every ordinary view model`() {
        appViewModelProvider[SessionViewModel::class]
        appViewModelProvider[SignInViewModel::class]
        sessionViewModelProvider[FeedViewModel::class]
        sessionViewModelProvider[ProfileViewModel::class]
    }

    @Test
    fun `assisted view models use the owner saved state handles`() {
        val signUpHandle = owner.savedStateHandle("signup")
        val postHandle = owner.savedStateHandle("post")
        val profileHandle = owner.savedStateHandle("profile")
        profileHandle["profileDraftInitialized"] = true

        appViewModelProvider["signup", SignUpViewModel::class]
        sessionViewModelProvider["post", CreatePostViewModel::class]
        val editProfile = sessionViewModelProvider["profile", EditProfileViewModel::class]

        assertTrue(signUpHandle.keys().contains("${SignUpViewModel::class.qualifiedName}.username"))
        assertTrue(postHandle.keys().contains("${CreatePostViewModel::class.qualifiedName}.body"))
        assertTrue(editProfile.uiState.value.isProfileLoaded)
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `session factories use distinct repositories and never initialize drafts from another session`() = runTest {
        val graph = createGraphFactory<TestGraph.Factory>().create(mockk(), mockk())
        val other = graph.sessionGraphFactory.create(profileClient("Other"))
        try {
            val first = sessionViewModelProvider["first", EditProfileViewModel::class]
            advanceUntilIdle()
            val sameSession = sessionViewModelProvider["same-session", EditProfileViewModel::class]
            val second = owner.provider(other.sessionViewModelFactory)["second", EditProfileViewModel::class]

            assertEquals("Sam", first.displayName.text.toString())
            assertEquals("Sam", sameSession.displayName.text.toString())
            assertEquals("", second.displayName.text.toString())
            advanceUntilIdle()
            assertEquals("Other", second.displayName.text.toString())
        } finally {
            other.cancelAndCloseClient()
        }
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `feed caches do not cross session factories`() = runTest {
        val graph = createGraphFactory<TestGraph.Factory>().create(mockk(), mockk())
        val firstGraph = graph.sessionGraphFactory.create(feedClient("first"))
        val secondGraph = graph.sessionGraphFactory.create(feedClient("second"))
        try {
            val first = owner.provider(firstGraph.sessionViewModelFactory)["feed-first", FeedViewModel::class]
            backgroundScope.launch { first.uiState.collect {} }
            advanceUntilIdle()
            assertEquals("first", first.uiState.value.posts.single().username)

            val second = owner.provider(secondGraph.sessionViewModelFactory)["feed-second", FeedViewModel::class]
            assertTrue(second.uiState.value.posts.isEmpty())
            backgroundScope.launch { second.uiState.collect {} }
            advanceUntilIdle()
            assertEquals("second", second.uiState.value.posts.single().username)
        } finally {
            firstGraph.cancelAndCloseClient()
            secondGraph.cancelAndCloseClient()
        }
    }

    private fun profileClient(displayName: String = "Sam") = HttpClient(MockEngine.config {
        dispatcher = StandardTestDispatcher()
        addHandler {
            respond(
                """{"username":"sam","postCount":1,"displayName":"$displayName","bio":"bio"}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
    }) {
        install(ContentNegotiation) { json() }
    }

    private fun feedClient(username: String) = HttpClient(MockEngine.config {
        dispatcher = StandardTestDispatcher()
        addHandler {
            respond(
                """[{"id":"1","authorId":"1","username":"$username","createdAt":"2026-01-01T00:00:00Z","body":"post","likes":0}]""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
    }) {
        install(ContentNegotiation) { json() }
    }

    @DependencyGraph(AppScope::class)
    interface TestGraph : ViewModelGraph {
        val sessionGraphFactory: SessionGraph.Factory

        @DependencyGraph.Factory
        fun interface Factory {
            fun create(
                @Provides authRepository: AuthRepository,
                @Provides sessionGraphOwner: SessionGraphOwner
            ): TestGraph
        }
    }

    private class TestOwner : SavedStateRegistryOwner, ViewModelStoreOwner {
        private val lifecycleRegistry = LifecycleRegistry.createUnsafe(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
        override val viewModelStore = ViewModelStore()

        init {
            savedStateController.performAttach()
            enableSavedStateHandles()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun provider(factory: ViewModelProvider.Factory): ViewModelProvider {
            return ViewModelProvider.create(viewModelStore, factory, creationExtras())
        }

        fun creationExtras(): MutableCreationExtras =
            MutableCreationExtras().apply {
                this[SAVED_STATE_REGISTRY_OWNER_KEY] = this@TestOwner
                this[VIEW_MODEL_STORE_OWNER_KEY] = this@TestOwner
            }

        fun savedStateHandle(key: String) = creationExtras().apply {
            this[ViewModelProvider.VIEW_MODEL_KEY] = key
        }.createSavedStateHandle()
    }
}
