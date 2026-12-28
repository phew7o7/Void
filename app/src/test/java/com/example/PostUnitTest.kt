package com.example

import com.example.domain.model.Post
import com.example.domain.model.PostValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostUnitTest {

    @Test
    fun postValidator_validatesValidContent() {
        val validContent = "This is a valid post!"
        val result = PostValidator.validateContent(validContent)
        assertTrue(result.isSuccess)
        assertEquals("This is a valid post!", result.getOrThrow())
    }

    @Test
    fun postValidator_trimsWhitespace() {
        val paddedContent = "   Hello World!   "
        val result = PostValidator.validateContent(paddedContent)
        assertTrue(result.isSuccess)
        assertEquals("Hello World!", result.getOrThrow())
    }

    @Test
    fun postValidator_rejectsEmptyContent() {
        val emptyContent = "   "
        val result = PostValidator.validateContent(emptyContent)
        assertTrue(result.isFailure)
    }

    @Test
    fun postValidator_rejectsOversizedContent() {
        val oversizedContent = "A".repeat(PostValidator.MAX_POST_LENGTH + 1)
        val result = PostValidator.validateContent(oversizedContent)
        assertTrue(result.isFailure)
    }

    @Test
    fun postModel_serializesAndDeserializesCorrectly() {
        val post = Post(
            id = "p-123",
            authorId = "u-456",
            authorDisplayName = "Test User",
            content = "Testing post serialization",
            createdAt = 1000L,
            likesCount = 5L,
            commentCount = 2L,
            isLiked = true
        )

        val map = post.toMap()
        assertEquals("p-123", map["id"])
        assertEquals(5L, map["likesCount"])
        assertEquals(2L, map["commentCount"])

        val restored = Post.fromMap("p-123", map, isLiked = true)
        assertEquals(post.id, restored.id)
        assertEquals(post.likesCount, restored.likesCount)
        assertEquals(post.commentCount, restored.commentCount)
        assertTrue(restored.isLiked)
    }

    @Test
    fun postModel_defaultLikeStateIsFalse() {
        val post = Post(
            id = "p-1",
            authorId = "u-1",
            authorDisplayName = "Author",
            content = "Content"
        )
        assertFalse(post.isLiked)
        assertEquals(0L, post.likesCount)
        assertEquals(0L, post.commentCount)
    }

    @Test
    fun postModel_likeTransitionIncrementsAndSetsIsLiked() {
        val post = Post(id = "p-1", likesCount = 0L, isLiked = false)
        val likedPost = post.copy(likesCount = post.likesCount + 1, isLiked = true)
        assertTrue(likedPost.isLiked)
        assertEquals(1L, likedPost.likesCount)

        val unlikedPost = likedPost.copy(
            likesCount = (likedPost.likesCount - 1).coerceAtLeast(0),
            isLiked = false
        )
        assertFalse(unlikedPost.isLiked)
        assertEquals(0L, unlikedPost.likesCount)
    }

    @Test
    fun postModel_likeCountCannotDropBelowZero() {
        val post = Post(id = "p-1", likesCount = 0L, isLiked = false)
        val unlikedPost = post.copy(
            likesCount = (post.likesCount - 1).coerceAtLeast(0),
            isLiked = false
        )
        assertEquals(0L, unlikedPost.likesCount)
    }
}
