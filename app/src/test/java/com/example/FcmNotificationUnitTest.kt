package com.example

import com.example.domain.model.FcmToken
import com.example.domain.model.NotificationPayload
import com.example.domain.model.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FcmNotificationUnitTest {

    @Test
    fun payload_parsesValidFollowPayload() {
        val data = mapOf(
            "type" to "FOLLOW",
            "actorId" to "user_123",
            "actorDisplayName" to "Alice",
            "recipientId" to "user_456",
            "notificationId" to "notif_follow_1"
        )
        val payload = NotificationPayload.fromData(data)
        assertEquals(NotificationType.FOLLOW, payload.type)
        assertEquals("user_123", payload.actorId)
        assertEquals("Alice", payload.actorDisplayName)
        assertEquals("user_456", payload.recipientId)
        assertEquals("notif_follow_1", payload.notificationId)
        assertEquals("profile/user_123", payload.getNavigationDestination())
        assertEquals("Alice followed you.", payload.getDisplayText())
    }

    @Test
    fun payload_handlesUnknownNotificationTypeGracefully() {
        val data = mapOf(
            "type" to "UNKNOWN_FUTURE_TYPE",
            "actorDisplayName" to "Bob"
        )
        val payload = NotificationPayload.fromData(data)
        assertNull(payload.type)
        assertNull(payload.getNavigationDestination())
        assertEquals("New notification on VOID.", payload.getDisplayText())
    }

    @Test
    fun payload_followNavigationTarget() {
        val payload = NotificationPayload(
            type = NotificationType.FOLLOW,
            notificationId = "n1",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "actor_abc",
            secondaryTargetId = null,
            messagePreview = null,
            title = null,
            body = null
        )
        assertEquals("profile/actor_abc", payload.getNavigationDestination())
    }

    @Test
    fun payload_likeNavigationTarget() {
        val payload = NotificationPayload(
            type = NotificationType.LIKE,
            notificationId = "n2",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "post_999",
            secondaryTargetId = null,
            messagePreview = null,
            title = null,
            body = null
        )
        assertEquals("comments/post_999", payload.getNavigationDestination())
        assertEquals("Alice liked your post.", payload.getDisplayText())
    }

    @Test
    fun payload_commentNavigationTarget() {
        val payload = NotificationPayload(
            type = NotificationType.COMMENT,
            notificationId = "n3",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "post_999",
            secondaryTargetId = "comment_111",
            messagePreview = "Great post!",
            title = null,
            body = null
        )
        assertEquals("comments/post_999", payload.getNavigationDestination())
        assertEquals("Alice commented on your post.", payload.getDisplayText())
    }

    @Test
    fun payload_replyNavigationTarget() {
        val payload = NotificationPayload(
            type = NotificationType.REPLY,
            notificationId = "n4",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "post_999",
            secondaryTargetId = "comment_222",
            messagePreview = "Thanks!",
            title = null,
            body = null
        )
        assertEquals("comments/post_999", payload.getNavigationDestination())
        assertEquals("Alice replied to your comment.", payload.getDisplayText())
    }

    @Test
    fun payload_messageNavigationTarget() {
        val payload = NotificationPayload(
            type = NotificationType.MESSAGE,
            notificationId = "n5",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "dm_actor_abc_rec_xyz",
            secondaryTargetId = "msg_333",
            messagePreview = "Hey",
            title = null,
            body = null
        )
        assertEquals("chat/dm_actor_abc_rec_xyz", payload.getNavigationDestination())
        assertEquals("Alice sent you a message.", payload.getDisplayText())
    }

    @Test
    fun payload_missingTargetIdReturnsNullDestination() {
        val likeWithoutTarget = NotificationPayload(
            type = NotificationType.LIKE,
            notificationId = "n2",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = null,
            secondaryTargetId = null,
            messagePreview = null,
            title = null,
            body = null
        )
        assertNull(likeWithoutTarget.getNavigationDestination())

        val messageWithoutTarget = NotificationPayload(
            type = NotificationType.MESSAGE,
            notificationId = "n5",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "",
            secondaryTargetId = null,
            messagePreview = null,
            title = null,
            body = null
        )
        assertNull(messageWithoutTarget.getNavigationDestination())
    }

    @Test
    fun payload_explicitBodyOverridesDerivedDisplayText() {
        val payloadWithCustomBody = NotificationPayload(
            type = NotificationType.FOLLOW,
            notificationId = "n1",
            actorId = "actor_abc",
            actorDisplayName = "Alice",
            recipientId = "rec_xyz",
            targetId = "actor_abc",
            secondaryTargetId = null,
            messagePreview = null,
            title = "Special Notice",
            body = "Alice followed your updates."
        )
        assertEquals("Alice followed your updates.", payloadWithCustomBody.getDisplayText())
    }

    @Test
    fun fcmToken_modelSerialization() {
        val token = FcmToken(
            token = "fcm_test_token_12345",
            platform = "android",
            createdAt = 1000L,
            updatedAt = 2000L
        )
        val map = token.toMap()
        assertEquals("fcm_test_token_12345", map["token"])
        assertEquals("android", map["platform"])
        assertEquals(1000L, map["createdAt"])
        assertEquals(2000L, map["updatedAt"])

        val parsed = FcmToken.fromMap(map)
        assertNotNull(parsed)
        assertEquals(token.token, parsed?.token)
        assertEquals(token.platform, parsed?.platform)
        assertEquals(token.createdAt, parsed?.createdAt)
        assertEquals(token.updatedAt, parsed?.updatedAt)
    }

    @Test
    fun fcmToken_fromMapReturnsNullIfTokenMissing() {
        val invalidMap = mapOf<String, Any>(
            "platform" to "android",
            "createdAt" to 1000L
        )
        val parsed = FcmToken.fromMap(invalidMap)
        assertNull(parsed)
    }
}
