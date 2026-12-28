package com.example.domain.model

object ConversationValidator {

    fun validateParticipants(participantIds: List<String>): Result<List<String>> {
        val trimmedIds = participantIds.map { it.trim() }
        if (trimmedIds.size != 2) {
            return Result.failure(IllegalArgumentException("Direct conversation must have exactly two participants."))
        }
        if (trimmedIds.any { it.isBlank() }) {
            return Result.failure(IllegalArgumentException("Participant IDs cannot be blank."))
        }
        if (trimmedIds[0] == trimmedIds[1]) {
            return Result.failure(IllegalArgumentException("You cannot start a conversation with yourself."))
        }
        return Result.success(trimmedIds.sorted())
    }

    fun generateDeterministicConversationId(userId1: String, userId2: String): Result<String> {
        val validation = validateParticipants(listOf(userId1, userId2))
        return validation.map { sorted ->
            "dm_${sorted[0]}_${sorted[1]}"
        }
    }
}
