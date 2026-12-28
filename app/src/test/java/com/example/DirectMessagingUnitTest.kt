package com.example

import com.example.domain.model.Conversation
import com.example.domain.model.ConversationValidator
import com.example.domain.model.Message
import com.example.domain.model.MessageValidator
import com.example.feature.chat.ChatUiState
import com.example.feature.chat.ConversationListUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectMessagingUnitTest {

    @Test
    fun messageValidator_trimsSurroundingWhitespaceAndPreservesInternal() {
        val input = "  Hello\nWorld!  "
        val result = MessageValidator.validateMessageContent(input)
        assertTrue(result.isSuccess)
        assertEquals("Hello\nWorld!", result.getOrNull())
    }

    @Test
    fun messageValidator_rejectsBlankMessage() {
        val blankInput = "   \n\t  "
        val result = MessageValidator.validateMessageContent(blankInput)
        assertTrue(result.isFailure)
        assertEquals("Message content cannot be blank.", result.exceptionOrNull()?.message)
    }

    @Test
    fun messageValidator_accepts2000Characters() {
        val maxInput = "a".repeat(2000)
        val result = MessageValidator.validateMessageContent(maxInput)
        assertTrue(result.isSuccess)
        assertEquals(2000, result.getOrNull()?.length)
    }

    @Test
    fun messageValidator_rejects2001Characters() {
        val overInput = "a".repeat(2001)
        val result = MessageValidator.validateMessageContent(overInput)
        assertTrue(result.isFailure)
        assertEquals("Message cannot exceed 2000 characters.", result.exceptionOrNull()?.message)
    }

    @Test
    fun conversationValidator_validatesExactlyTwoParticipants() {
        val oneParticipant = listOf("user-1")
        val threeParticipants = listOf("user-1", "user-2", "user-3")

        assertTrue(ConversationValidator.validateParticipants(oneParticipant).isFailure)
        assertTrue(ConversationValidator.validateParticipants(threeParticipants).isFailure)

        val twoValid = listOf("user-1", "user-2")
        val validResult = ConversationValidator.validateParticipants(twoValid)
        assertTrue(validResult.isSuccess)
        assertEquals(listOf("user-1", "user-2"), validResult.getOrNull())
    }

    @Test
    fun conversationValidator_rejectsBlankParticipantIds() {
        val blankResult = ConversationValidator.validateParticipants(listOf("user-1", ""))
        assertTrue(blankResult.isFailure)
        assertEquals("Participant IDs cannot be blank.", blankResult.exceptionOrNull()?.message)
    }

    @Test
    fun conversationValidator_rejectsSelfConversation() {
        val selfResult = ConversationValidator.generateDeterministicConversationId("user-alice", "user-alice")
        assertTrue(selfResult.isFailure)
        assertEquals("You cannot start a conversation with yourself.", selfResult.exceptionOrNull()?.message)
    }

    @Test
    fun conversationValidator_deterministicId_producesSameIdRegardlessOfOrder() {
        val idAB = ConversationValidator.generateDeterministicConversationId("user_A", "user_B").getOrNull()
        val idBA = ConversationValidator.generateDeterministicConversationId("user_B", "user_A").getOrNull()

        assertEquals(idAB, idBA)
        assertEquals("dm_user_A_user_B", idAB)
    }

    @Test
    fun chatUiState_transitionsCorrectly() {
        val initial = ChatUiState(isLoading = true)
        assertTrue(initial.isLoading)
        assertTrue(initial.messages.isEmpty())

        val msg = Message(
            id = "m1",
            conversationId = "c1",
            senderId = "u1",
            content = "Hello there",
            createdAt = 1000L
        )

        val withMessages = initial.copy(
            isLoading = false,
            messages = listOf(msg),
            errorMessage = null
        )
        assertFalse(withMessages.isLoading)
        assertEquals(1, withMessages.messages.size)
        assertEquals("Hello there", withMessages.messages.first().content)
    }

    @Test
    fun chatUiState_sendingGuardPreventsDuplicateSends() {
        val idleState = ChatUiState(isSending = false)
        val canSendWhenIdle = !idleState.isSending
        assertTrue(canSendWhenIdle)

        val sendingState = ChatUiState(isSending = true)
        val canSendWhenSending = !sendingState.isSending
        assertFalse(canSendWhenSending)
    }

    @Test
    fun conversationListUiState_transitionsCorrectly() {
        // Initial state
        val initial = ConversationListUiState()
        assertTrue(initial.isLoading)
        assertTrue(initial.conversations.isEmpty())
        assertEquals(null, initial.errorMessage)

        // Empty state
        val emptyState = initial.copy(
            conversations = emptyList(),
            isLoading = false,
            errorMessage = null
        )
        assertFalse(emptyState.isLoading)
        assertTrue(emptyState.conversations.isEmpty())
        assertEquals(null, emptyState.errorMessage)

        // Error state
        val errorState = initial.copy(
            isLoading = false,
            errorMessage = "Permission denied."
        )
        assertFalse(errorState.isLoading)
        assertEquals("Permission denied.", errorState.errorMessage)

        // Success state with conversations
        val conv = Conversation(
            id = "c1",
            participantIds = listOf("u1", "u2"),
            lastMessage = "Hey there",
            createdAt = 1000L
        )
        val successState = initial.copy(
            conversations = listOf(conv),
            isLoading = false,
            errorMessage = null
        )
        assertFalse(successState.isLoading)
        assertEquals(1, successState.conversations.size)
        assertEquals("Hey there", successState.conversations.first().lastMessage)
    }
}
