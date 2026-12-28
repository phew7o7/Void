package com.example.domain.model

object CommentValidator {
    const val MAX_COMMENT_LENGTH = 500

    fun validateContent(content: String): Result<String> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Comment cannot be empty."))
        }
        if (trimmed.length > MAX_COMMENT_LENGTH) {
            return Result.failure(
                IllegalArgumentException("Comment exceeds maximum length of $MAX_COMMENT_LENGTH characters.")
            )
        }
        return Result.success(trimmed)
    }
}
