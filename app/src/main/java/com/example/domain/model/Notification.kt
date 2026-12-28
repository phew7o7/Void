package com.example.domain.model

data class Notification(
    val id: String,
    val recipientId: String,
    val actorId: String,
    val actorDisplayName: String,
    val type: NotificationType,
    val targetId: String? = null,
    val secondaryTargetId: String? = null,
    val messagePreview: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
) {
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "recipientId" to recipientId,
            "actorId" to actorId,
            "actorDisplayName" to actorDisplayName,
            "type" to type.name,
            "targetId" to targetId,
            "secondaryTargetId" to secondaryTargetId,
            "messagePreview" to messagePreview,
            "createdAt" to createdAt,
            "isRead" to isRead
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): Notification {
            val typeStr = map["type"] as? String ?: NotificationType.FOLLOW.name
            val type = try {
                NotificationType.valueOf(typeStr)
            } catch (e: Exception) {
                NotificationType.FOLLOW
            }

            return Notification(
                id = map["id"] as? String ?: "",
                recipientId = map["recipientId"] as? String ?: "",
                actorId = map["actorId"] as? String ?: "",
                actorDisplayName = map["actorDisplayName"] as? String ?: "Someone",
                type = type,
                targetId = map["targetId"] as? String,
                secondaryTargetId = map["secondaryTargetId"] as? String,
                messagePreview = map["messagePreview"] as? String,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                isRead = (map["isRead"] as? Boolean) ?: false
            )
        }
    }
}
