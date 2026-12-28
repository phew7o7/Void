package com.example

import com.example.domain.model.FollowValidator
import com.example.domain.model.PublicProfile
import com.example.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialUnitTest {

    @Test
    fun followValidator_normalizesSearchQuery() {
        val query = "  Alice_Bob  "
        val normalized = FollowValidator.normalizeSearchQuery(query)
        assertEquals("alice_bob", normalized)
    }

    @Test
    fun followValidator_rejectsSelfFollow() {
        val result = FollowValidator.validateFollow(currentUserId = "user-123", targetUserId = "user-123")
        assertTrue(result.isFailure)
        assertEquals("You cannot follow yourself.", result.exceptionOrNull()?.message)
    }

    @Test
    fun followValidator_acceptsValidFollow() {
        val result = FollowValidator.validateFollow(currentUserId = "user-123", targetUserId = "user-456")
        assertTrue(result.isSuccess)
    }

    @Test
    fun followValidator_rejectsBlankIds() {
        val blankCurrent = FollowValidator.validateFollow(currentUserId = "", targetUserId = "user-456")
        assertTrue(blankCurrent.isFailure)

        val blankTarget = FollowValidator.validateFollow(currentUserId = "user-123", targetUserId = "")
        assertTrue(blankTarget.isFailure)
    }

    @Test
    fun publicProfile_fromMap_mapsFieldsCorrectly() {
        val map = mapOf(
            "displayName" to "Neo",
            "followersCount" to 15L,
            "followingCount" to 8L,
            "email" to "neo@matrix.org", // Should not be in public profile
            "originalName" to "Thomas Anderson" // Should not be in public profile
        )

        val profile = PublicProfile.fromMap(uid = "user-neo", map = map, isFollowing = true)
        assertEquals("user-neo", profile.uid)
        assertEquals("Neo", profile.displayName)
        assertEquals(15L, profile.followersCount)
        assertEquals(8L, profile.followingCount)
        assertTrue(profile.isFollowing)
    }

    @Test
    fun publicProfile_handlesMissingCountsGracefully() {
        val map = mapOf("displayName" to "Morpheus")
        val profile = PublicProfile.fromMap(uid = "user-morpheus", map = map)
        assertEquals(0L, profile.followersCount)
        assertEquals(0L, profile.followingCount)
        assertFalse(profile.isFollowing)
    }

    @Test
    fun userModel_preservesLowercaseDisplayName() {
        val user = User(
            uid = "u-1",
            displayName = "Trinity",
            originalName = "Trinity",
            email = "trinity@matrix.org"
        )

        assertEquals("trinity", user.displayNameLowercase)

        val map = user.toMap()
        assertEquals("trinity", map["displayNameLowercase"])

        val restored = User.fromMap(map)
        assertEquals("trinity", restored.displayNameLowercase)
    }

    @Test
    fun followCount_transitionsAndBoundaries() {
        var followersCount = 0L
        var followingCount = 0L

        // Follow action
        followersCount += 1
        followingCount += 1
        assertEquals(1L, followersCount)
        assertEquals(1L, followingCount)

        // Unfollow action
        followersCount = (followersCount - 1).coerceAtLeast(0)
        followingCount = (followingCount - 1).coerceAtLeast(0)
        assertEquals(0L, followersCount)
        assertEquals(0L, followingCount)

        // Prevent negative count boundary
        followersCount = (followersCount - 1).coerceAtLeast(0)
        followingCount = (followingCount - 1).coerceAtLeast(0)
        assertEquals(0L, followersCount)
        assertEquals(0L, followingCount)
    }
}
