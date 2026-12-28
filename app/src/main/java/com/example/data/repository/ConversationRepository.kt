package com.example.data.repository

import com.example.domain.model.Conversation
import com.example.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    suspend fun getOrCreateConversation(otherUserId: String): Result<Conversation>
    suspend fun getConversation(conversationId: String): Result<Conversation>
    fun observeConversations(): Flow<List<Conversation>>
    fun observeMessages(conversationId: String, limit: Int = 50): Flow<List<Message>>
    suspend fun sendMessage(conversationId: String, content: String): Result<Message>
    suspend fun loadOlderMessages(conversationId: String, beforeCreatedAt: Long, limit: Int = 50): Result<List<Message>>
}
