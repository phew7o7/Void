package com.example.domain.model

object NotificationValidator {

    fun validateNotification(notification: Notification): Result<Unit> {
        if (notification.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Notification ID cannot be blank."))
        }
        if (notification.recipientId.isBlank()) {
            return Result.failure(IllegalArgumentException("Recipient ID cannot be blank."))
        }
        if (notification.actorId.isBlank()) {
            return Result.failure(IllegalArgumentException("Actor ID cannot be blank."))
        }
        if (notification.recipientId == notification.actorId) {
            return Result.failure(IllegalArgumentException("Cannot send a notification to oneself."))
        }
        if (notification.createdAt <= 0) {
            return Result.failure(IllegalArgumentException("Creation timestamp must be positive."))
        }

        when (notification.type) {
            NotificationType.LIKE -> {
                if (notification.targetId.isNullOrBlank()) {
                    return Result.failure(IllegalArgumentException("LIKE notification requires a valid target post ID."))
                }
            }
            NotificationType.COMMENT -> {
                if (notification.targetId.isNullOrBlank()) {
                    return Result.failure(IllegalArgumentException("COMMENT notification requires a valid target post ID."))
                }
            }
            NotificationType.REPLY -> {
                if (notification.targetId.isNullOrBlank()) {
                    return Result.failure(IllegalArgumentException("REPLY notification requires a valid target post ID."))
                }
            }
            NotificationType.MESSAGE -> {
                if (notification.targetId.isNullOrBlank()) {
                    return Result.failure(IllegalArgumentException("MESSAGE notification requires a valid target conversation ID."))
                }
            }
            NotificationType.FOLLOW -> {
                // targetId can be actorId or null; no strict requirement
            }
        }

        return Result.success(Unit)
    }
}
