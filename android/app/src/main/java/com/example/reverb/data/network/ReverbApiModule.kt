package com.example.reverb.data.network

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.GraphPrivate
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android

@ContributesTo(AppScope::class)
@BindingContainer
object ReverbApiModule {
    @Provides
    @GraphPrivate
    @SingleIn(AppScope::class)
    fun provideAuthenticationApiClient(): HttpClient = HttpClient(Android) {
        configureApi()
    }
}
