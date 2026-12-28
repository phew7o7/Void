package com.example.domain.model

data class NotificationPayload(
    val type: NotificationType?,
    val notificationId: String?,
    val actorId: String?,
    val actorDisplayName: String?,
    val recipientId: String?,
    val targetId: String?,
    val secondaryTargetId: String?,
    val messagePreview: String?,
    val title: String?,
    val body: String?
) {
    fun getNavigationDestination(): String? {
        return when (type) {
            NotificationType.FOLLOW -> {
                if (!actorId.isNullOrBlank()) "profile/$actorId" else null
            }
            NotificationType.LIKE -> {
                if (!targetId.isNullOrBlank()) "comments/$targetId" else null
            }
            NotificationType.COMMENT, NotificationType.REPLY -> {
                if (!targetId.isNullOrBlank()) "comments/$targetId" else null
            }
            NotificationType.MESSAGE -> {
                if (!targetId.isNullOrBlank()) "chat/$targetId" else null
            }
            null -> null
        }
    }

    fun getDeepLinkDestination(): String? {
        val base = getNavigationDestination() ?: return null
        if ((type == NotificationType.COMMENT || type == NotificationType.REPLY) && !secondaryTargetId.isNullOrBlank()) {
            return "$base?highlightCommentId=$secondaryTargetId"
        }
        return base
    }

    fun getDisplayText(): String {
        if (!body.isNullOrBlank()) return body

        val name = actorDisplayName?.ifBlank { "Someone" } ?: "Someone"
        return when (type) {
            NotificationType.FOLLOW -> "$name followed you."
            NotificationType.LIKE -> "$name liked your post."
            NotificationType.COMMENT -> "$name commented on your post."
            NotificationType.REPLY -> "$name replied to your comment."
            NotificationType.MESSAGE -> "$name sent you a message."
            null -> "New notification on VOID."
        }
    }

    companion object {
        fun fromData(data: Map<String, String>): NotificationPayload {
            val typeStr = data["type"]
            val type = typeStr?.let {
                try {
                    NotificationType.valueOf(it.trim().uppercase())
                } catch (e: Exception) {
                    null
                }
            }

            return NotificationPayload(
                type = type,
                notificationId = data["notificationId"],
                actorId = data["actorId"],
                actorDisplayName = data["actorDisplayName"],
                recipientId = data["recipientId"],
                targetId = data["targetId"],
                secondaryTargetId = data["secondaryTargetId"],
                messagePreview = data["messagePreview"],
                title = data["title"],
                body = data["body"]
            )
        }
    }
}
