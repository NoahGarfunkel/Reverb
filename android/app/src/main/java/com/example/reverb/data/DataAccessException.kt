package com.example.reverb.data

internal enum class DataAccessFailure {
    Connectivity,
    General,
    OutcomeUnknown
}

internal class DataAccessException(
    val failure: DataAccessFailure = DataAccessFailure.General
) : Exception()
