package com.example.data.repository

import com.example.domain.model.PublicProfile
import com.example.domain.model.PublicProfileSearchPage
import com.example.domain.model.SocialGraphPage
import kotlinx.coroutines.flow.Flow

interface SocialRepository {
    suspend fun searchUsers(query: String, currentUserId: String? = null): Result<List<PublicProfile>>

    suspend fun searchUsersPage(
        query: String,
        currentUserId: String? = null,
        pageSize: Int = 15,
        cursorDisplayNameLowercase: String? = null
    ): Result<PublicProfileSearchPage> {
        return searchUsers(query, currentUserId).map { list ->
            PublicProfileSearchPage(users = list.take(pageSize), nextCursor = null, hasMore = false)
        }
    }

    suspend fun getSuggestedPublicProfiles(
        currentUserId: String? = null,
        limit: Int = 8
    ): Result<List<PublicProfile>> = Result.success(emptyList())

    suspend fun getPublicProfile(targetUserId: String, currentUserId: String? = null): Result<PublicProfile>
    fun observeFollowState(currentUserId: String, targetUserId: String): Flow<Boolean>
    suspend fun followUser(currentUserId: String, targetUserId: String): Result<Unit>
    suspend fun unfollowUser(currentUserId: String, targetUserId: String): Result<Unit>

    suspend fun loadFollowersPage(
        targetUserId: String,
        currentUserId: String?,
        pageSize: Int = 20,
        lastCreatedAt: Long? = null
    ): Result<SocialGraphPage>

    suspend fun loadFollowingPage(
        targetUserId: String,
        currentUserId: String?,
        pageSize: Int = 20,
        lastCreatedAt: Long? = null
    ): Result<SocialGraphPage>
}
