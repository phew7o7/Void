package com.example

import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.NotificationValidator
import com.example.feature.notifications.NotificationUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationUnitTest {

    @Test
    fun notificationValidator_validatesValidNotification() {
        val notif = Notification(
            id = "notif_1",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            targetId = "user_a",
            createdAt = 1000L,
            isRead = false
        )
        val result = NotificationValidator.validateNotification(notif)
        assertTrue(result.isSuccess)
    }

    @Test
    fun notificationValidator_rejectsSelfNotification() {
        val selfNotif = Notification(
            id = "notif_self",
            recipientId = "user_a",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.LIKE,
            targetId = "post_1",
            createdAt = 1000L
        )
        val result = NotificationValidator.validateNotification(selfNotif)
        assertTrue(result.isFailure)
        assertEquals("Cannot send a notification to oneself.", result.exceptionOrNull()?.message)
    }

    @Test
    fun notificationValidator_rejectsBlankIds() {
        val blankId = Notification(
            id = "",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            createdAt = 1000L
        )
        assertTrue(NotificationValidator.validateNotification(blankId).isFailure)

        val blankRecipient = Notification(
            id = "notif_1",
            recipientId = "",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            createdAt = 1000L
        )
        assertTrue(NotificationValidator.validateNotification(blankRecipient).isFailure)

        val blankActor = Notification(
            id = "notif_1",
            recipientId = "user_b",
            actorId = "",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            createdAt = 1000L
        )
        assertTrue(NotificationValidator.validateNotification(blankActor).isFailure)
    }

    @Test
    fun notificationValidator_rejectsInvalidCreatedAt() {
        val invalidTime = Notification(
            id = "notif_1",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            createdAt = 0L
        )
        val result = NotificationValidator.validateNotification(invalidTime)
        assertTrue(result.isFailure)
        assertEquals("Creation timestamp must be positive.", result.exceptionOrNull()?.message)
    }

    @Test
    fun notificationValidator_followNotificationRequirements() {
        val followNotif = Notification(
            id = "notif_follow",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            createdAt = 1000L
        )
        assertTrue(NotificationValidator.validateNotification(followNotif).isSuccess)
    }

    @Test
    fun notificationValidator_likeNotificationRequiresTargetPostId() {
        val likeWithoutTarget = Notification(
            id = "notif_like",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.LIKE,
            targetId = null,
            createdAt = 1000L
        )
        val result = NotificationValidator.validateNotification(likeWithoutTarget)
        assertTrue(result.isFailure)
        assertEquals("LIKE notification requires a valid target post ID.", result.exceptionOrNull()?.message)

        val likeWithTarget = likeWithoutTarget.copy(targetId = "post_123")
        assertTrue(NotificationValidator.validateNotification(likeWithTarget).isSuccess)
    }

    @Test
    fun notificationValidator_commentNotificationRequiresTargetPostId() {
        val commentWithoutTarget = Notification(
            id = "notif_comment",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.COMMENT,
            targetId = "",
            createdAt = 1000L
        )
        val result = NotificationValidator.validateNotification(commentWithoutTarget)
        assertTrue(result.isFailure)
        assertEquals("COMMENT notification requires a valid target post ID.", result.exceptionOrNull()?.message)

        val commentWithTarget = commentWithoutTarget.copy(targetId = "post_123", secondaryTargetId = "comment_456")
        assertTrue(NotificationValidator.validateNotification(commentWithTarget).isSuccess)
    }

    @Test
    fun notificationValidator_replyNotificationRequiresTargetPostId() {
        val replyWithoutTarget = Notification(
            id = "notif_reply",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.REPLY,
            targetId = null,
            createdAt = 1000L
        )
        val result = NotificationValidator.validateNotification(replyWithoutTarget)
        assertTrue(result.isFailure)
        assertEquals("REPLY notification requires a valid target post ID.", result.exceptionOrNull()?.message)

        val replyWithTarget = replyWithoutTarget.copy(targetId = "post_123", secondaryTargetId = "comment_456")
        assertTrue(NotificationValidator.validateNotification(replyWithTarget).isSuccess)
    }

    @Test
    fun notificationValidator_messageNotificationRequiresTargetConversationId() {
        val messageWithoutTarget = Notification(
            id = "notif_msg",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.MESSAGE,
            targetId = null,
            createdAt = 1000L
        )
        val result = NotificationValidator.validateNotification(messageWithoutTarget)
        assertTrue(result.isFailure)
        assertEquals("MESSAGE notification requires a valid target conversation ID.", result.exceptionOrNull()?.message)

        val messageWithTarget = messageWithoutTarget.copy(targetId = "dm_user_a_user_b")
        assertTrue(NotificationValidator.validateNotification(messageWithTarget).isSuccess)
    }

    @Test
    fun notification_readStateTransition() {
        val unread = Notification(
            id = "notif_1",
            recipientId = "user_b",
            actorId = "user_a",
            actorDisplayName = "Alice",
            type = NotificationType.FOLLOW,
            createdAt = 1000L,
            isRead = false
        )
        assertFalse(unread.isRead)

        val read = unread.copy(isRead = true)
        assertTrue(read.isRead)
    }

    @Test
    fun notificationUiState_calculatesUnreadCountCorrectly() {
        val n1 = Notification("n1", "ub", "ua", "Alice", NotificationType.FOLLOW, createdAt = 1, isRead = false)
        val n2 = Notification("n2", "ub", "ua", "Alice", NotificationType.LIKE, targetId = "p1", createdAt = 2, isRead = true)
        val n3 = Notification("n3", "ub", "ua", "Alice", NotificationType.MESSAGE, targetId = "c1", createdAt = 3, isRead = false)

        val list = listOf(n1, n2, n3)
        val unreadCount = list.count { !it.isRead }
        assertEquals(2, unreadCount)

        val state = NotificationUiState(
            notifications = list,
            unreadCount = unreadCount,
            isLoading = false
        )
        assertEquals(2, state.unreadCount)
        assertEquals(3, state.notifications.size)
        assertFalse(state.isLoading)
    }

    @Test
    fun notificationUiState_paginationBehavior() {
        val stateInitial = NotificationUiState(isLoading = true, hasMore = false)
        assertTrue(stateInitial.isLoading)

        val notificationsPage1 = (1..30).map { i ->
            Notification("n$i", "ub", "ua", "Alice", NotificationType.FOLLOW, createdAt = i.toLong(), isRead = true)
        }
        val stateWithPage1 = NotificationUiState(
            notifications = notificationsPage1,
            isLoading = false,
            hasMore = true
        )
        assertEquals(30, stateWithPage1.notifications.size)
        assertTrue(stateWithPage1.hasMore)
        assertFalse(stateWithPage1.isLoading)

        val olderNotifications = (31..40).map { i ->
            Notification("n$i", "ub", "ua", "Alice", NotificationType.FOLLOW, createdAt = i.toLong(), isRead = true)
        }
        val stateWithPage2 = stateWithPage1.copy(
            notifications = stateWithPage1.notifications + olderNotifications,
            isLoadingOlder = false,
            hasMore = false
        )
        assertEquals(40, stateWithPage2.notifications.size)
        assertFalse(stateWithPage2.hasMore)
    }
}
