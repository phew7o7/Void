package com.example

import com.example.domain.model.GuestAccountUtil
import com.example.domain.model.PublicProfile
import com.example.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserDataPrivacyUnitTest {

    @Test
    fun publicProfile_serializationContainsOnlyPublicFields() {
        val profile = PublicProfile(
            uid = "user_abc",
            displayName = "Alex Vance",
            followersCount = 42L,
            followingCount = 10L,
            isFollowing = true
        )

        val map = profile.toMap()
        assertEquals("user_abc", map["uid"])
        assertEquals("Alex Vance", map["displayName"])
        assertEquals("alex vance", map["displayNameLowercase"])
        assertEquals(42L, map["followersCount"])
        assertEquals(10L, map["followingCount"])

        // CRITICAL PRIVACY CHECKS: No private account fields in public profile map
        assertFalse(map.containsKey("email"))
        assertFalse(map.containsKey("originalName"))
        assertFalse(map.containsKey("createdAt"))

        val restored = PublicProfile.fromMap("user_abc", map, isFollowing = true)
        assertEquals("user_abc", restored.uid)
        assertEquals("Alex Vance", restored.displayName)
        assertEquals(42L, restored.followersCount)
        assertEquals(10L, restored.followingCount)
        assertTrue(restored.isFollowing)
    }

    @Test
    fun privateUser_serializationPreservesPrivateFields() {
        val user = User(
            uid = "user_priv_123",
            displayName = "Alex New",
            originalName = "Alex Original",
            email = "alex@example.com",
            isAnonymous = false,
            createdAt = 1700000000000L
        )

        val map = user.toMap()
        assertEquals("user_priv_123", map["uid"])
        assertEquals("Alex New", map["displayName"])
        assertEquals("Alex Original", map["originalName"])
        assertEquals("alex@example.com", map["email"])
        assertEquals(1700000000000L, map["createdAt"])
        assertEquals(false, map["isAnonymous"])

        val restored = User.fromMap(map)
        assertEquals("user_priv_123", restored.uid)
        assertEquals("Alex New", restored.displayName)
        assertEquals("Alex Original", restored.originalName)
        assertEquals("alex@example.com", restored.email)
        assertEquals(1700000000000L, restored.createdAt)
        assertFalse(restored.isAnonymous)
    }

    @Test
    fun guestPublicProfile_creationHasNoEmailOrOriginalName() {
        val guestUid = "anon_user_7777"
        val guestName = GuestAccountUtil.generateGuestDisplayName(guestUid)

        val guestUser = User(
            uid = guestUid,
            displayName = guestName,
            originalName = guestName,
            email = null,
            isAnonymous = true
        )

        val guestPublicProfile = PublicProfile(
            uid = guestUid,
            displayName = guestName,
            followersCount = 0L,
            followingCount = 0L
        )

        val publicMap = guestPublicProfile.toMap()
        assertEquals(guestUid, publicMap["uid"])
        assertEquals(guestName, publicMap["displayName"])
        assertFalse(publicMap.containsKey("email"))
        assertFalse(publicMap.containsKey("originalName"))

        val privateMap = guestUser.toMap()
        assertFalse(privateMap.containsKey("email"))
        assertEquals(true, privateMap["isAnonymous"])
    }

    @Test
    fun search_usesPublicProfileFieldsForFiltering() {
        val profiles = listOf(
            PublicProfile(uid = "1", displayName = "Alice Cooper"),
            PublicProfile(uid = "2", displayName = "Bob Dylan"),
            PublicProfile(uid = "3", displayName = "Charlie Brown"),
            PublicProfile(uid = "4", displayName = "Alice Wonder")
        )

        val query = "alice"
        val results = profiles.filter {
            it.displayNameLowercase.startsWith(query)
        }

        assertEquals(2, results.size)
        assertEquals("Alice Cooper", results[0].displayName)
        assertEquals("Alice Wonder", results[1].displayName)
    }

    @Test
    fun followUnfollow_counterTransitionsOnPublicProfile() {
        val initialProfile = PublicProfile(
            uid = "target_user",
            displayName = "Creator",
            followersCount = 10L,
            followingCount = 5L,
            isFollowing = false
        )

        // Follow transition
        val afterFollow = initialProfile.copy(
            followersCount = initialProfile.followersCount + 1,
            isFollowing = true
        )
        assertEquals(11L, afterFollow.followersCount)
        assertTrue(afterFollow.isFollowing)

        // Unfollow transition
        val afterUnfollow = afterFollow.copy(
            followersCount = (afterFollow.followersCount - 1).coerceAtLeast(0),
            isFollowing = false
        )
        assertEquals(10L, afterUnfollow.followersCount)
        assertFalse(afterUnfollow.isFollowing)

        // Zero boundary check (no negative counters)
        val zeroFollowers = PublicProfile(uid = "newbie", displayName = "Newbie", followersCount = 0L)
        val clamped = (zeroFollowers.followersCount - 1).coerceAtLeast(0)
        assertEquals(0L, clamped)
    }

    @Test
    fun displayNameSynchronization_updatesBothRepresentations() {
        val uid = "user_sync_1"
        val oldName = "OldName"
        val newName = "UpdatedName"

        var user = User(uid = uid, displayName = oldName, originalName = oldName, email = "u@test.com")
        var publicProfile = PublicProfile(uid = uid, displayName = oldName)

        assertEquals("OldName", user.displayName)
        assertEquals("OldName", publicProfile.displayName)

        // Synchronize display name update across both
        user = user.copy(displayName = newName)
        publicProfile = publicProfile.copy(
            displayName = newName,
            displayNameLowercase = newName.lowercase(java.util.Locale.ROOT)
        )

        assertEquals("UpdatedName", user.displayName)
        assertEquals("OldName", user.originalName) // Immutable originalName remains unchanged
        assertEquals("UpdatedName", publicProfile.displayName)
        assertEquals("updatedname", publicProfile.displayNameLowercase)
    }
}
