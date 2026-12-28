package com.example.domain.model

data class Conversation(
    val id: String,
    val participantIds: List<String>,
    val participantProfiles: List<PublicProfile> = emptyList(),
    val lastMessage: String? = null,
    val lastMessageSenderId: String? = null,
    val lastMessageAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getOtherParticipantProfile(currentUserId: String?): PublicProfile? {
        return participantProfiles.firstOrNull { it.uid != currentUserId }
    }

    fun getOtherParticipantId(currentUserId: String?): String? {
        return participantIds.firstOrNull { it != currentUserId }
    }

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "participantIds" to participantIds,
            "lastMessage" to lastMessage,
            "lastMessageSenderId" to lastMessageSenderId,
            "lastMessageAt" to lastMessageAt,
            "createdAt" to createdAt
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>, participantProfiles: List<PublicProfile> = emptyList()): Conversation {
            @Suppress("UNCHECKED_CAST")
            val participantIds = (map["participantIds"] as? List<String>) ?: emptyList()
            return Conversation(
                id = map["id"] as? String ?: "",
                participantIds = participantIds,
                participantProfiles = participantProfiles,
                lastMessage = map["lastMessage"] as? String,
                lastMessageSenderId = map["lastMessageSenderId"] as? String,
                lastMessageAt = (map["lastMessageAt"] as? Number)?.toLong(),
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}
