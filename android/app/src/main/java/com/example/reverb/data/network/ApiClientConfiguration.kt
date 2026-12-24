package com.example.reverb.data.network

import com.example.reverb.BuildConfig
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.Url
import io.ktor.http.takeFrom
import io.ktor.serialization.kotlinx.json.json

internal fun HttpClientConfig<*>.configureApi() {
    expectSuccess = true
    install(ContentNegotiation) { json() }
    defaultRequest { url { takeFrom(Url(BuildConfig.API_BASE_URL)) } }
}
