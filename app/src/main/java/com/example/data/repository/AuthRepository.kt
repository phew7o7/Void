package com.example.data.repository

import android.content.Context
import com.example.domain.model.AuthState
import com.example.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val authState: StateFlow<AuthState>

    suspend fun signInWithGoogle(context: Context): Result<Unit>
    suspend fun signInAnonymously(): Result<Unit>
    suspend fun createProfile(displayName: String): Result<User>
    suspend fun signOut()
    suspend fun checkUserProfile(uid: String, email: String)

    /**
     * Updates the in-memory authenticated user immediately, with no Firestore round trip.
     * Used when another part of the app (e.g. profile editing) already wrote the change to
     * Firestore itself and just needs authState to reflect the new data without re-reading it.
     */
    fun updateCachedUser(user: User)
}
