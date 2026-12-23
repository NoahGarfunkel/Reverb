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
import com.example.reverb.data.repository.PostRepository
import com.example.reverb.data.repository.ProfileRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import kotlin.test.assertTrue

@ExtendWith(MainDispatcherExtension::class)
class AppViewModelFactoryTest {
    private lateinit var owner: TestOwner
    private lateinit var provider: ViewModelProvider

    @BeforeEach
    fun setUp() {
        mockkConstructor(Bundle::class)
        every { anyConstructed<Bundle>().containsKey(any()) } returns false
        val auth = mockk<AuthRepository>()
        val posts = mockk<PostRepository>()
        val profiles = mockk<ProfileRepository>()
        every { posts.feed } returns MutableStateFlow(emptyList())
        every { posts.profilePosts } returns MutableStateFlow(emptyList())
        every { profiles.profile } returns MutableStateFlow(null)
        val factory = createGraphFactory<TestGraph.Factory>()
            .create(auth, posts, profiles)
            .metroViewModelFactory
        owner = TestOwner()
        provider = owner.provider(factory)
    }

    @AfterEach
    fun tearDown() {
        if (::owner.isInitialized) owner.viewModelStore.clear()
        unmockkConstructor(Bundle::class)
    }

    @Test
    fun `factory creates every ordinary view model`() {
        provider[SessionViewModel::class]
        provider[SignInViewModel::class]
        provider[FeedViewModel::class]
        provider[ProfileViewModel::class]
    }

    @Test
    fun `assisted view models use the owner saved state handles`() {
        val signUpHandle = owner.savedStateHandle("signup")
        val postHandle = owner.savedStateHandle("post")
        val profileHandle = owner.savedStateHandle("profile")
        profileHandle["profileDraftInitialized"] = true

        provider["signup", SignUpViewModel::class]
        provider["post", CreatePostViewModel::class]
        val editProfile = provider["profile", EditProfileViewModel::class]

        assertTrue(signUpHandle.keys().contains("${SignUpViewModel::class.qualifiedName}.username"))
        assertTrue(postHandle.keys().contains("${CreatePostViewModel::class.qualifiedName}.body"))
        assertTrue(editProfile.uiState.value.isProfileLoaded)
    }

    @DependencyGraph(AppScope::class)
    interface TestGraph : ViewModelGraph {
        @DependencyGraph.Factory
        fun interface Factory {
            fun create(
                @Provides authRepository: AuthRepository,
                @Provides postRepository: PostRepository,
                @Provides profileRepository: ProfileRepository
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
