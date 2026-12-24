package com.example.reverb.ui

sealed interface SessionStatus {
    data object Loading : SessionStatus
    data object Error : SessionStatus
    data object SignedIn : SessionStatus
    data object SignedOut : SessionStatus
}
