package com.example.domain.model

object ProfileValidator {
    fun validateDisplayName(name: String): Result<String> {
        val trimmed = name.trim()
        return when {
            trimmed.isBlank() -> Result.failure(IllegalArgumentException("Display name cannot be empty."))
            trimmed.length < 2 -> Result.failure(IllegalArgumentException("Display name must be at least 2 characters."))
            trimmed.length > 30 -> Result.failure(IllegalArgumentException("Display name cannot exceed 30 characters."))
            else -> Result.success(trimmed)
        }
    }
}
