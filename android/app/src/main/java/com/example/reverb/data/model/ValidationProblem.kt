package com.example.reverb.data.model

import kotlinx.serialization.Serializable

@Serializable
internal data class ValidationProblem(
    val type: String? = null,
    val title: String? = null,
    val status: Int? = null,
    val detail: String? = null,
    val instance: String? = null,
    val errors: Map<String, List<String>>
)
