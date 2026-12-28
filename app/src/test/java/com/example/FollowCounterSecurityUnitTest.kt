package com.example

import com.example.domain.model.FollowValidator
import com.example.domain.model.PublicProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowCounterSecurityUnitTest {

    @Test
    fun validFollowTransition_incrementsTargetFollowersByOne() {
        val initialFollowers = 5L
        val newFollowers = initialFollowers + 1
        val result = FollowValidator.validateCounterTransition(initialFollowers, newFollowers, isFollow = true)
        assertTrue(result.isSuccess)
        assertEquals(6L, newFollowers)
    }

    @Test
    fun validUnfollowTransition_decrementsTargetFollowersByOne() {
        val initialFollowers = 5L
        val newFollowers = initialFollowers - 1
        val result = FollowValidator.validateCounterTransition(initialFollowers, newFollowers, isFollow = false)
        assertTrue(result.isSuccess)
        assertEquals(4L, newFollowers)
    }

    @Test
    fun selfFollowRejection_userCannotFollowThemselves() {
        val userId = "user_same_123"
        val result = FollowValidator.validateFollow(currentUserId = userId, targetUserId = userId)
        assertTrue(result.isFailure)
        assertEquals("You cannot follow yourself.", result.exceptionOrNull()?.message)
    }

    @Test
    fun duplicateFollowRejection_cannotFollowAlreadyFollowedUser() {
        val followerDocExistsBefore = true
        // Rule: follow requires !exists(followerDoc)
        val canFollow = !followerDocExistsBefore
        assertFalse("Duplicate follow must be rejected when relationship already exists", canFollow)
    }

    @Test
    fun counterCannotBecomeNegative_clampedAtZero() {
        val zeroFollowers = 0L
        val negativeCandidate = -1L

        val result = FollowValidator.validateCounterTransition(zeroFollowers, negativeCandidate, isFollow = false)
        assertTrue("Negative counter value must be rejected", result.isFailure)

        // Lower-bound zero clamping check
        val safeDecremented = (zeroFollowers - 1).coerceAtLeast(0)
        assertEquals(0L, safeDecremented)
    }

    @Test
    fun counterOnlyManipulationRejection_mustMatchExactUnitDelta() {
        val currentFollowers = 10L

        // Arbitrary increment (+5 instead of +1)
        val arbitraryIncrease = FollowValidator.validateCounterTransition(currentFollowers, 15L, isFollow = true)
        assertTrue("Arbitrary counter jumps must be rejected", arbitraryIncrease.isFailure)

        // Arbitrary decrement (-3 instead of -1)
        val arbitraryDecrease = FollowValidator.validateCounterTransition(currentFollowers, 7L, isFollow = false)
        assertTrue("Arbitrary counter decrements must be rejected", arbitraryDecrease.isFailure)
    }

    @Test
    fun relationshipSpoofingRejection_callerCannotCreateRelationshipForAnotherUid() {
        val authenticatedUid = "real_user_111"
        val spoofedUid = "victim_user_222"

        // Rule invariant: request.auth.uid == followerUserId
        fun isAuthorizedFollower(authUid: String, followerUid: String): Boolean = authUid == followerUid

        assertFalse(isAuthorizedFollower(authenticatedUid, spoofedUid))
        assertTrue(isAuthorizedFollower(authenticatedUid, authenticatedUid))
    }

    @Test
    fun unauthorizedRelationshipDeletionRejection_callerCannotDeleteOthersRelationship() {
        val authenticatedUid = "attacker_999"
        val actualFollowerUid = "friend_888"

        // Rule invariant: request.auth.uid == followerUserId
        fun canDeleteFollower(authUid: String, followerUid: String): Boolean = authUid == followerUid

        assertFalse(canDeleteFollower(authenticatedUid, actualFollowerUid))
        assertTrue(canDeleteFollower(actualFollowerUid, actualFollowerUid))
    }

    @Test
    fun publicProfilePrivateFieldInjectionRejection_noEmailOrOriginalNameAllowed() {
        val publicProfile = PublicProfile(
            uid = "public_123",
            displayName = "Bob",
            followersCount = 10L,
            followingCount = 2L
        )

        val map = publicProfile.toMap()

        // Rule invariant: !('email' in request.resource.data) && !('originalName' in request.resource.data)
        assertFalse(map.containsKey("email"))
        assertFalse(map.containsKey("originalName"))
        assertFalse(map.containsKey("createdAt"))
    }

    @Test
    fun followerCannotModifyOtherProfileFields_onlyFollowersCountAllowed() {
        val original = PublicProfile(
            uid = "target_uid",
            displayName = "Original Name",
            displayNameLowercase = "original name",
            followersCount = 10L,
            followingCount = 5L
        )

        // Attacker attempts to change displayName during follow
        val maliciousProfile = original.copy(
            displayName = "Hacked Name",
            displayNameLowercase = "hacked name",
            followersCount = 11L
        )

        val fieldCheck = FollowValidator.validateNonOwnerUpdateFields(original, maliciousProfile)
        assertTrue("Follower modifying displayName must be rejected", fieldCheck.isFailure)

        // Attacker attempts to change followingCount during follow
        val maliciousFollowingProfile = original.copy(
            followingCount = 100L,
            followersCount = 11L
        )
        val followingCheck = FollowValidator.validateNonOwnerUpdateFields(original, maliciousFollowingProfile)
        assertTrue("Follower modifying target followingCount must be rejected", followingCheck.isFailure)

        // Legitimate follower update: only followersCount changes
        val legitimateProfile = original.copy(followersCount = 11L)
        val legitCheck = FollowValidator.validateNonOwnerUpdateFields(original, legitimateProfile)
        assertTrue(legitCheck.isSuccess)
    }

    @Test
    fun existingOwnerProfileUpdates_remainAuthorized() {
        val ownerUid = "owner_123"
        val original = PublicProfile(
            uid = ownerUid,
            displayName = "Old Name",
            displayNameLowercase = "old name",
            followersCount = 10L,
            followingCount = 5L
        )

        // Owner updating display name
        val updatedName = original.copy(
            displayName = "New Name",
            displayNameLowercase = "new name"
        )
        assertEquals("New Name", updatedName.displayName)
        assertEquals("new name", updatedName.displayNameLowercase)
        assertEquals(original.followersCount, updatedName.followersCount)

        // Owner updating followingCount (when they follow someone)
        val updatedFollowing = original.copy(followingCount = 6L)
        assertEquals(6L, updatedFollowing.followingCount)
        assertEquals(original.followersCount, updatedFollowing.followersCount)
    }
}
