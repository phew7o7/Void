package com.example

import com.example.domain.model.FollowValidator
import com.example.domain.model.PublicProfile
import com.example.domain.model.SocialGraphPage
import com.example.feature.profile.RelationshipListUiState
import com.example.feature.profile.RelationshipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialGraphUnitTest {

    @Test
    fun socialGraphPage_handlesEmptyList() {
        val emptyPage = SocialGraphPage(
            users = emptyList(),
            nextCursor = null,
            hasMore = false
        )
        assertTrue(emptyPage.users.isEmpty())
        assertNull(emptyPage.nextCursor)
        assertFalse(emptyPage.hasMore)
    }

    @Test
    fun socialGraphPage_handlesPaginationCursorAndHasMore() {
        val users = listOf(
            PublicProfile(uid = "u-1", displayName = "User 1"),
            PublicProfile(uid = "u-2", displayName = "User 2")
        )
        val page = SocialGraphPage(
            users = users,
            nextCursor = 1700000000000L,
            hasMore = true
        )
        assertEquals(2, page.users.size)
        assertEquals(1700000000000L, page.nextCursor)
        assertTrue(page.hasMore)
    }

    @Test
    fun followValidator_rejectsBlankUserIdForSocialGraph() {
        val result = FollowValidator.validateFollow(currentUserId = "", targetUserId = "target-123")
        assertTrue(result.isFailure)

        val targetResult = FollowValidator.validateFollow(currentUserId = "user-123", targetUserId = "")
        assertTrue(targetResult.isFailure)
    }

    @Test
    fun relationshipListUiState_selfDetectionLogic() {
        val currentUserId = "my-user-id"
        val otherUser = PublicProfile(uid = "other-user-id", displayName = "Alice")
        val selfUser = PublicProfile(uid = "my-user-id", displayName = "Me")

        val isOtherSelf = currentUserId == otherUser.uid
        val isSelfUserSelf = currentUserId == selfUser.uid

        assertFalse(isOtherSelf)
        assertTrue(isSelfUserSelf)
    }

    @Test
    fun relationshipListUiState_followStateTransitions() {
        val user = PublicProfile(uid = "target-1", displayName = "Bob", isFollowing = false)
        val state = RelationshipListUiState(users = listOf(user))

        // Optimistic follow toggle
        val updatedUsers = state.users.map {
            if (it.uid == "target-1") it.copy(isFollowing = true) else it
        }
        val followingState = state.copy(users = updatedUsers)
        assertTrue(followingState.users.first().isFollowing)

        // Optimistic unfollow toggle
        val unfollowedUsers = followingState.users.map {
            if (it.uid == "target-1") it.copy(isFollowing = false) else it
        }
        val unfollowedState = followingState.copy(users = unfollowedUsers)
        assertFalse(unfollowedState.users.first().isFollowing)
    }

    @Test
    fun relationshipListUiState_paginationGuardsPreventDuplicateRequests() {
        // When already loading more or no more pages, load request should be guarded
        val stateLoadingMore = RelationshipListUiState(isLoadingMore = true, hasMore = true)
        val shouldAllowLoadMore1 = !stateLoadingMore.isLoading && !stateLoadingMore.isLoadingMore && stateLoadingMore.hasMore
        assertFalse(shouldAllowLoadMore1)

        val stateNoMore = RelationshipListUiState(isLoadingMore = false, hasMore = false)
        val shouldAllowLoadMore2 = !stateNoMore.isLoading && !stateNoMore.isLoadingMore && stateNoMore.hasMore
        assertFalse(shouldAllowLoadMore2)

        val stateReady = RelationshipListUiState(isLoading = false, isLoadingMore = false, hasMore = true)
        val shouldAllowLoadMore3 = !stateReady.isLoading && !stateReady.isLoadingMore && stateReady.hasMore
        assertTrue(shouldAllowLoadMore3)
    }

    @Test
    fun relationshipType_distinguishesFollowersAndFollowing() {
        val followersType = RelationshipType.FOLLOWERS
        val followingType = RelationshipType.FOLLOWING

        assertEquals("FOLLOWERS", followersType.name)
        assertEquals("FOLLOWING", followingType.name)
    }
}
