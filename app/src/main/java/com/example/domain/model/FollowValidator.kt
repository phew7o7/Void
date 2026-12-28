package com.example.domain.model

import java.util.Locale

object FollowValidator {

    fun validateFollow(currentUserId: String, targetUserId: String): Result<Unit> {
        if (currentUserId.isBlank()) {
            return Result.failure(IllegalArgumentException("You must be authenticated to follow a user."))
        }
        if (targetUserId.isBlank()) {
            return Result.failure(IllegalArgumentException("Target user ID cannot be blank."))
        }
        if (currentUserId == targetUserId) {
            return Result.failure(IllegalArgumentException("You cannot follow yourself."))
        }
        return Result.success(Unit)
    }

    fun normalizeSearchQuery(query: String): String {
        return query.trim().lowercase(Locale.ROOT)
    }

    /**
     * Invariant check verifying a follower counter transition against relationship rules.
     */
    fun validateCounterTransition(
        currentFollowers: Long,
        newFollowers: Long,
        isFollow: Boolean
    ): Result<Unit> {
        if (newFollowers < 0) {
            return Result.failure(IllegalStateException("Followers count cannot become negative."))
        }
        if (isFollow && newFollowers != currentFollowers + 1) {
            return Result.failure(IllegalStateException("Follow operation must increment followersCount by exactly 1."))
        }
        if (!isFollow && newFollowers != (currentFollowers - 1).coerceAtLeast(0)) {
            return Result.failure(IllegalStateException("Unfollow operation must decrement followersCount by exactly 1."))
        }
        return Result.success(Unit)
    }

    /**
     * Invariant check ensuring a non-owner follower cannot modify fields other than followersCount.
     */
    fun validateNonOwnerUpdateFields(
        originalProfile: PublicProfile,
        updatedProfile: PublicProfile
    ): Result<Unit> {
        if (originalProfile.displayName != updatedProfile.displayName) {
            return Result.failure(SecurityException("Follower cannot alter target user's displayName."))
        }
        if (originalProfile.displayNameLowercase != updatedProfile.displayNameLowercase) {
            return Result.failure(SecurityException("Follower cannot alter target user's displayNameLowercase."))
        }
        if (originalProfile.followingCount != updatedProfile.followingCount) {
            return Result.failure(SecurityException("Follower cannot alter target user's followingCount."))
        }
        return Result.success(Unit)
    }
}
