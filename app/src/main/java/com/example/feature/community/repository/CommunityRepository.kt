package com.example.feature.community.repository

import com.example.domain.model.Comment
import com.example.domain.model.Post
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Firebase-independent Community Repository interface.
 */
interface CommunityRepository {
    fun getCommunities(): Flow<List<Community>>
    fun getCommunity(id: String): Flow<Community?>
    fun getCommunityPosts(communityId: String): Flow<List<Post>>
    fun getCommunityMembers(communityId: String): Flow<List<CommunityMember>>
    suspend fun joinCommunity(communityId: String, userId: String): Result<Unit>
    suspend fun leaveCommunity(communityId: String, userId: String): Result<Unit>
    suspend fun requestJoinPrivateGroup(communityId: String, userId: String): Result<Unit>

    fun observeCommunityPost(communityId: String, postId: String): Flow<Post?> = flowOf(null)
    fun getCommunityPostComments(communityId: String, postId: String): Flow<Result<List<Comment>>> =
        flowOf(Result.success(emptyList()))
    suspend fun toggleLikeCommunityPost(communityId: String, postId: String, userId: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Community reactions unavailable."))
    suspend fun createCommunityPostComment(
        communityId: String,
        postId: String,
        authorId: String,
        authorDisplayName: String,
        content: String,
        parentCommentId: String? = null
    ): Result<Comment> = Result.failure(UnsupportedOperationException("Community comments unavailable."))
}
