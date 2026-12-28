package com.example.domain.model

sealed interface AuthState {
    object Loading : AuthState
    object Unauthenticated : AuthState
    data class AuthenticatedNeedsProfile(
        val uid: String,
        val email: String
    ) : AuthState
    data class Authenticated(
        val user: User
    ) : AuthState

    val isAnonymousUser: Boolean
        get() = (this as? Authenticated)?.user?.isAnonymous == true
}
