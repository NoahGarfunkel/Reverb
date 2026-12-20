package com.example.reverb.data

internal enum class RegistrationFailure { UsernameTaken, Other }

internal class InvalidRegistrationException(val failures: Set<RegistrationFailure>) : Exception()

internal class InvalidCredentialsException : Exception()
