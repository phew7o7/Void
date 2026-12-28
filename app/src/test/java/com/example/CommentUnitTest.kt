package com.example

import com.example.domain.model.Comment
import com.example.domain.model.CommentValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentUnitTest {

    @Test
    fun commentValidator_validatesValidComment() {
        val content = "This is a great thought!"
        val result = CommentValidator.validateContent(content)
        assertTrue(result.isSuccess)
        assertEquals("This is a great thought!", result.getOrThrow())
    }

    @Test
    fun commentValidator_trimsWhitespace() {
        val padded = "   Helpful reply here   "
        val result = CommentValidator.validateContent(padded)
        assertTrue(result.isSuccess)
        assertEquals("Helpful reply here", result.getOrThrow())
    }

    @Test
    fun commentValidator_rejectsEmptyComment() {
        val empty = ""
        val result = CommentValidator.validateContent(empty)
        assertTrue(result.isFailure)
    }

    @Test
    fun commentValidator_rejectsWhitespaceOnlyComment() {
        val whitespaceOnly = "    \n\t   "
        val result = CommentValidator.validateContent(whitespaceOnly)
        assertTrue(result.isFailure)
    }

    @Test
    fun commentValidator_acceptsExactly500CharacterComment() {
        val exact500 = "A".repeat(500)
        val result = CommentValidator.validateContent(exact500)
        assertTrue(result.isSuccess)
        assertEquals(500, result.getOrThrow().length)
    }

    @Test
    fun commentValidator_rejectsExactly501CharacterComment() {
        val exact501 = "B".repeat(501)
        val result = CommentValidator.validateContent(exact501)
        assertTrue(result.isFailure)
    }

    @Test
    fun commentModel_createsValidTopLevelAndReply() {
        val topLevel = Comment(
            id = "c-1",
            postId = "p-1",
            parentCommentId = null,
            authorId = "u-1",
            authorDisplayName = "Author",
            content = "Top level comment",
            createdAt = 1000L
        )
        assertNull(topLevel.parentCommentId)

        val reply = Comment(
            id = "c-2",
            postId = "p-1",
            parentCommentId = "c-1",
            authorId = "u-2",
            authorDisplayName = "Replier",
            content = "Valid nested reply",
            createdAt = 2000L
        )
        assertNotNull(reply.parentCommentId)
        assertEquals("c-1", reply.parentCommentId)

        val map = reply.toMap()
        assertEquals("c-1", map["parentCommentId"])
        val restored = Comment.fromMap("c-2", map)
        assertEquals("c-1", restored.parentCommentId)
    }
}
