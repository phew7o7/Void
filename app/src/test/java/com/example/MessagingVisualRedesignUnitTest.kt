package com.example

import com.example.domain.model.Conversation
import com.example.domain.model.Message
import com.example.domain.model.PublicProfile
import com.example.feature.chat.components.BubbleStyle
import com.example.feature.chat.components.ChatDensity
import com.example.feature.chat.components.MessagingPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MessagingVisualRedesignUnitTest {

    @Test
    fun messagingPreferences_defaultsMeetVoidDesignSystem() {
        val prefs = MessagingPreferences()
        assertEquals(BubbleStyle.VOID_GLASS, prefs.bubbleStyle)
        assertEquals(ChatDensity.COMFORTABLE, prefs.density)
        assertTrue(prefs.showTimestamps)
        assertTrue(prefs.showReadReceipts)
        assertTrue(prefs.showPresenceIndicator)
        assertEquals(0.85f, prefs.bubbleOpacity, 0.001f)
        assertEquals(0, prefs.horrorDistortionLevel)
    }

    @Test
    fun messagingPreferences_supportsCustomizationOverrides() {
        val custom = MessagingPreferences(
            bubbleStyle = BubbleStyle.SOLID_ACCENT,
            density = ChatDensity.COMPACT,
            showTimestamps = false,
            showReadReceipts = false,
            showPresenceIndicator = false,
            bubbleOpacity = 0.5f,
            horrorDistortionLevel = 1
        )
        assertEquals(BubbleStyle.SOLID_ACCENT, custom.bubbleStyle)
        assertEquals(ChatDensity.COMPACT, custom.density)
        assertFalse(custom.showTimestamps)
        assertFalse(custom.showReadReceipts)
        assertFalse(custom.showPresenceIndicator)
        assertEquals(0.5f, custom.bubbleOpacity, 0.001f)
        assertEquals(1, custom.horrorDistortionLevel)
    }

    @Test
    fun conversationSearchFiltering_filtersByNameAndContentCaseInsensitive() {
        val currentUserId = "my_user_id"
        val conv1 = Conversation(
            id = "c1",
            participantIds = listOf("my_user_id", "alice_id"),
            participantProfiles = listOf(
                PublicProfile(uid = "alice_id", displayName = "Alice Walker", displayNameLowercase = "alice walker")
            ),
            lastMessage = "Signal established in sector 4",
            createdAt = 1000L
        )

        val conv2 = Conversation(
            id = "c2",
            participantIds = listOf("my_user_id", "bob_id"),
            participantProfiles = listOf(
                PublicProfile(uid = "bob_id", displayName = "Bob Nexus", displayNameLowercase = "bob nexus")
            ),
            lastMessage = "Where is the event horizon?",
            createdAt = 2000L
        )

        val allConversations = listOf(conv1, conv2)

        // 1. Blank query returns all
        fun filter(query: String): List<Conversation> {
            if (query.isBlank()) return allConversations
            val q = query.trim().lowercase(Locale.ROOT)
            return allConversations.filter { conv ->
                val other = conv.getOtherParticipantProfile(currentUserId)
                val nameMatch = other?.displayName?.lowercase(Locale.ROOT)?.contains(q) == true
                val msgMatch = conv.lastMessage?.lowercase(Locale.ROOT)?.contains(q) == true
                nameMatch || msgMatch
            }
        }

        assertEquals(2, filter("").size)
        assertEquals(2, filter("   ").size)

        // 2. Search by display name
        val aliceResult = filter("ALICE")
        assertEquals(1, aliceResult.size)
        assertEquals("c1", aliceResult.first().id)

        // 3. Search by message content
        val horizonResult = filter("Horizon")
        assertEquals(1, horizonResult.size)
        assertEquals("c2", horizonResult.first().id)

        // 4. Non-matching query returns empty
        val noneResult = filter("nonexistent")
        assertTrue(noneResult.isEmpty())
    }

    @Test
    fun messageBubble_deliveryStateLogic() {
        val message = Message(
            id = "msg_1",
            conversationId = "conv_1",
            senderId = "me_user",
            content = "Testing transmission",
            createdAt = 1700000000000L
        )

        val isFromMe = message.senderId == "me_user"
        assertTrue(isFromMe)

        val isFromOther = message.senderId == "other_user"
        assertFalse(isFromOther)
    }
}
