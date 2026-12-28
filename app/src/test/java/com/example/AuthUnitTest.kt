package com.example

import com.example.domain.model.AuthState
import com.example.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthUnitTest {

    @Test
    fun userMapConversion_isCorrect() {
        val originalUser = User(
            uid = "test-uid-123",
            displayName = "Observer",
            originalName = "Observer",
            email = "user@example.com",
            createdAt = 1700000000000L
        )

        val map = originalUser.toMap()
        assertEquals("test-uid-123", map["uid"])
        assertEquals("Observer", map["displayName"])
        assertEquals("Observer", map["originalName"])
        assertEquals("user@example.com", map["email"])
        assertEquals(1700000000000L, map["createdAt"])

        val reconstructedUser = User.fromMap(map)
        assertEquals(originalUser.uid, reconstructedUser.uid)
        assertEquals(originalUser.displayName, reconstructedUser.displayName)
        assertEquals(originalUser.originalName, reconstructedUser.originalName)
        assertEquals(originalUser.email, reconstructedUser.email)
        assertEquals(originalUser.createdAt, reconstructedUser.createdAt)
    }

    @Test
    fun authStateHierarchy_isVerified() {
        val loadingState: AuthState = AuthState.Loading
        val unauthenticatedState: AuthState = AuthState.Unauthenticated
        val needsProfileState: AuthState = AuthState.AuthenticatedNeedsProfile("uid1", "test@example.com")
        val user = User("uid1", "Test", "Test", "test@example.com")
        val authenticatedState: AuthState = AuthState.Authenticated(user)

        assertTrue(loadingState is AuthState.Loading)
        assertTrue(unauthenticatedState is AuthState.Unauthenticated)
        assertTrue(needsProfileState is AuthState.AuthenticatedNeedsProfile)
        assertTrue(authenticatedState is AuthState.Authenticated)
    }
}
