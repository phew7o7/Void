package com.example.domain.model

object MessageValidator {
    const val MAX_MESSAGE_LENGTH = 2000

    fun validateMessageContent(rawContent: String): Result<String> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message content cannot be blank."))
        }
        if (trimmed.length > MAX_MESSAGE_LENGTH) {
            return Result.failure(IllegalArgumentException("Message cannot exceed $MAX_MESSAGE_LENGTH characters."))
        }
        return Result.success(trimmed)
    }
}
