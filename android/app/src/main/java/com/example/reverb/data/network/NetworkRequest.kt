package com.example.reverb.data.network

import com.example.reverb.data.DataAccessException
import com.example.reverb.data.DataAccessFailure
import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.ServerResponseException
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

        val failure = when (exception) {
            is IOException -> DataAccessFailure.Connectivity
            is ServerResponseException -> DataAccessFailure.OutcomeUnknown
            else -> DataAccessFailure.General
        }
        throw DataAccessException(failure = failure)
    }
}
