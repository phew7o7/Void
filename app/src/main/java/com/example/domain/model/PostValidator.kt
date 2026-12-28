package com.example.domain.model

object PostValidator {
    const val MAX_POST_LENGTH = 500

    fun validateContent(content: String): Result<String> {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Post content cannot be empty."))
        }
        if (trimmed.length > MAX_POST_LENGTH) {
            return Result.failure(IllegalArgumentException("Post content exceeds maximum length of $MAX_POST_LENGTH characters."))
        }
        return Result.success(trimmed)
    }
}
