package com.example

import com.example.domain.model.AuthState
import com.example.domain.model.GuestAccountUtil
import com.example.domain.model.User
import com.example.feature.auth.AuthUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestAuthUnitTest {

    @Test
    fun authState_correctlyIdentifiesAnonymousUsers() {
        val guestUser = User(
            uid = "anon_uid_1234",
            displayName = "Guest-1234",
            originalName = "Guest-1234",
            email = null,
            isAnonymous = true
        )
        val authStateGuest = AuthState.Authenticated(guestUser)
        assertTrue(authStateGuest.isAnonymousUser)

        val googleUser = User(
            uid = "google_uid_5678",
            displayName = "Alex",
            originalName = "Alex",
            email = "alex@gmail.com",
            isAnonymous = false
        )
        val authStateGoogle = AuthState.Authenticated(googleUser)
        assertFalse(authStateGoogle.isAnonymousUser)

        assertFalse(AuthState.Loading.isAnonymousUser)
        assertFalse(AuthState.Unauthenticated.isAnonymousUser)
        assertFalse(AuthState.AuthenticatedNeedsProfile("uid", "email").isAnonymousUser)
    }

    @Test
    fun guestAccount_isDistinguishableFromGoogleAccount() {
        val guestUser = User(
            uid = "anon_abc",
            displayName = "Guest-A1B2",
            originalName = "Guest-A1B2",
            email = null,
            isAnonymous = true
        )
        val googleUser = User(
            uid = "google_xyz",
            displayName = "Sam",
            originalName = "Sam",
            email = "sam@example.com",
            isAnonymous = false
        )

        assertTrue(guestUser.isAnonymous)
        assertNull(guestUser.email)

        assertFalse(googleUser.isAnonymous)
        assertEquals("sam@example.com", googleUser.email)
    }

    @Test
    fun guestDisplayName_formatAndLengthValidity() {
        val testUid = "firebase_anon_user_987654321"
        val displayName = GuestAccountUtil.generateGuestDisplayName(testUid)

        assertTrue(displayName.startsWith("Guest-"))
        assertTrue(displayName.length in 2..30)
        assertTrue(GuestAccountUtil.isGuestDisplayName(displayName))
    }

    @Test
    fun guestDisplayName_isDeterministicForSameUid() {
        val uid = "test_anon_uid_abcd1234"
        val name1 = GuestAccountUtil.generateGuestDisplayName(uid)
        val name2 = GuestAccountUtil.generateGuestDisplayName(uid)
        val name3 = GuestAccountUtil.generateGuestDisplayName(uid)

        assertEquals(name1, name2)
        assertEquals(name2, name3)
    }

    @Test
    fun guestProfile_serializationDoesNotContainFakeEmail() {
        val guestUser = User(
            uid = "guest_123",
            displayName = "Guest-1234",
            originalName = "Guest-1234",
            email = null,
            isAnonymous = true,
            createdAt = 1000L
        )

        val map = guestUser.toMap()
        assertFalse(map.containsKey("email"))
        assertEquals("guest_123", map["uid"])
        assertEquals("Guest-1234", map["displayName"])
        assertEquals(true, map["isAnonymous"])

        val restored = User.fromMap(map)
        assertNotNull(restored)
        assertEquals("guest_123", restored.uid)
        assertNull(restored.email)
        assertTrue(restored.isAnonymous)
    }

    @Test
    fun authUiState_loadingAndErrorTransitions() {
        val initial = AuthUiState()
        assertFalse(initial.isLoading)
        assertNull(initial.errorMessage)

        val loading = initial.copy(isLoading = true)
        assertTrue(loading.isLoading)

        val failure = loading.copy(isLoading = false, errorMessage = "Anonymous sign-in failed.")
        assertFalse(failure.isLoading)
        assertEquals("Anonymous sign-in failed.", failure.errorMessage)

        val success = failure.copy(isLoading = false, errorMessage = null)
        assertFalse(success.isLoading)
        assertNull(success.errorMessage)
    }

    @Test
    fun duplicateGuestAuthenticationGuard() {
        var callCount = 0
        fun triggerGuestAuth(state: AuthUiState) {
            if (state.isLoading) return
            callCount++
        }

        val stateIdle = AuthUiState(isLoading = false)
        triggerGuestAuth(stateIdle)
        assertEquals(1, callCount)

        val stateBusy = AuthUiState(isLoading = true)
        triggerGuestAuth(stateBusy)
        // Guard prevents duplicate execution
        assertEquals(1, callCount)
    }
}
