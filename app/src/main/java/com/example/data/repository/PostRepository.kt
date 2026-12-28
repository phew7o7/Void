package com.example.data.repository

import com.example.domain.model.Comment
import com.example.domain.model.Post
import com.example.domain.model.PostSearchPage
import com.example.domain.model.VoidMedia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface PostRepository {
    fun getPosts(currentUserId: String? = null): Flow<Result<List<Post>>>
    suspend fun getPostById(postId: String, currentUserId: String? = null): Result<Post?> = Result.success(null)
    fun observePost(postId: String, currentUserId: String? = null): Flow<Result<Post?>> = emptyFlow()
    suspend fun searchRecentPosts(
        query: String,
        currentUserId: String? = null,
        pageSize: Int = 30,
        cursorCreatedAt: Long? = null
    ): Result<PostSearchPage> = Result.success(PostSearchPage())
    suspend fun createPost(authorId: String, authorDisplayName: String, content: String): Result<Post>
    suspend fun createPost(
        authorId: String,
        authorDisplayName: String,
        content: String,
        mediaAttachments: List<VoidMedia>
    ): Result<Post> {
        if (mediaAttachments.isNotEmpty()) {
            return Result.failure(UnsupportedOperationException("Media attachments are not supported by this repository."))
        }
        return createPost(authorId, authorDisplayName, content)
    }
    suspend fun likePost(postId: String, userId: String): Result<Unit>
    suspend fun unlikePost(postId: String, userId: String): Result<Unit>
    fun getComments(postId: String): Flow<Result<List<Comment>>>
    fun getComments(postId: String, limit: Int): Flow<Result<List<Comment>>> = getComments(postId)
    suspend fun refreshComments(postId: String, limit: Int = 50): Result<List<Comment>> = Result.success(emptyList())
    suspend fun createComment(
        postId: String,
        authorId: String,
        authorDisplayName: String,
        content: String,
        parentCommentId: String? = null
    ): Result<Comment>
}
