package com.example.reverb.data.network

import android.util.Log
import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.plugins.ResponseException
import io.ktor.http.BadContentTypeFormatException
import io.ktor.serialization.ContentConvertException
import kotlinx.io.IOException

internal suspend fun <T> networkRequest(
    request: suspend () -> T
): T {
    try {
        return request()
    } catch (exception: Exception) {
        val isExpectedFailure = exception is ResponseException ||
            exception is IOException ||
            exception is BadContentTypeFormatException ||
            exception is NoTransformationFoundException ||
            exception is ContentConvertException
        if (!isExpectedFailure) throw exception

        Log.w("Network", "API request failed: ${exception::class.simpleName}")
        val failure = if (exception is IOException) {
            DataAccessFailure.Connectivity
        } else {
            DataAccessFailure.General
        }
        throw DataAccessException(failure, exception)
    }
}
