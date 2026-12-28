package com.example.data.repository

import android.util.Log
import com.example.core.util.NotificationRepositoryProvider
import com.example.domain.model.Conversation
import com.example.domain.model.ConversationValidator
import com.example.domain.model.Message
import com.example.domain.model.MessageValidator
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.PublicProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class ConversationRepositoryImpl(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
    private val socialRepository: SocialRepository
) : ConversationRepository {

    companion object {
        private const val TAG = "ConversationRepoImpl"
        private const val CONVERSATIONS_COLLECTION = "conversations"
        private const val MESSAGES_SUBCOLLECTION = "messages"
        private const val PUBLIC_PROFILES_COLLECTION = "publicProfiles"
        private const val QUERY_TIMEOUT_MS = 10_000L
    }

    override suspend fun getOrCreateConversation(otherUserId: String): Result<Conversation> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be authenticated."))

        val convIdResult = ConversationValidator.generateDeterministicConversationId(currentUid, otherUserId)
        if (convIdResult.isFailure) {
            return Result.failure(convIdResult.exceptionOrNull()!!)
        }
        val convId = convIdResult.getOrThrow()

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val docRef = firestore.collection(CONVERSATIONS_COLLECTION).document(convId)
                val snapshot = docRef.get().await()

                val otherProfileResult = socialRepository.getPublicProfile(otherUserId, currentUid)
                val otherProfile = otherProfileResult.getOrNull()
                val profiles = if (otherProfile != null) listOf(otherProfile) else emptyList()

                if (snapshot.exists() && snapshot.data != null) {
                    val conversation = Conversation.fromMap(snapshot.data!!, participantProfiles = profiles)
                    Result.success(conversation)
                } else {
                    val sorted = listOf(currentUid, otherUserId).sorted()
                    val now = System.currentTimeMillis()
                    val newConv = Conversation(
                        id = convId,
                        participantIds = sorted,
                        participantProfiles = profiles,
                        lastMessage = null,
                        lastMessageSenderId = null,
                        lastMessageAt = now,
                        createdAt = now
                    )
                    docRef.set(newConv.toMap()).await()
                    Result.success(newConv)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting or creating conversation with $otherUserId", e)
            Result.failure(e)
        }
    }

    override suspend fun getConversation(conversationId: String): Result<Conversation> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be authenticated."))

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val docRef = firestore.collection(CONVERSATIONS_COLLECTION).document(conversationId)
                val snapshot = docRef.get().await()
                if (!snapshot.exists() || snapshot.data == null) {
                    return@withTimeout Result.failure(NoSuchElementException("Conversation not found."))
                }

                val data = snapshot.data!!
                @Suppress("UNCHECKED_CAST")
                val participantIds = (data["participantIds"] as? List<String>) ?: emptyList()
                val otherUid = participantIds.firstOrNull { it != currentUid }

                val profiles = mutableListOf<PublicProfile>()
                if (otherUid != null) {
                    val profileResult = socialRepository.getPublicProfile(otherUid, currentUid)
                    profileResult.getOrNull()?.let { profiles.add(it) }
                }

                Result.success(Conversation.fromMap(data, participantProfiles = profiles))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching conversation $conversationId", e)
            Result.failure(e)
        }
    }

    override fun observeConversations(): Flow<List<Conversation>> = callbackFlow {
        val currentUid = firebaseAuth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            close(IllegalStateException("User is not signed in."))
            return@callbackFlow
        }

        val query = firestore.collection(CONVERSATIONS_COLLECTION)
            .whereArrayContains("participantIds", currentUid)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error listening to conversations: ${error.message}", error)
                close(error)
                return@addSnapshotListener
            }

            if (snapshot == null) {
                close(Exception("Conversation snapshot was null"))
                return@addSnapshotListener
            }

            if (snapshot.isEmpty) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            val rawConversations = snapshot.documents.mapNotNull { doc ->
                doc.data?.let { Conversation.fromMap(it) }
            }.sortedByDescending { it.lastMessageAt ?: it.createdAt }

            // Immediately emit raw conversations so UI displays instantly without waiting for profile lookups
            trySend(rawConversations)

            // Collect other user IDs for batch profile resolution
            val otherUids = rawConversations.mapNotNull { it.getOtherParticipantId(currentUid) }.distinct()
            if (otherUids.isEmpty()) {
                return@addSnapshotListener
            }

            // Resolve profiles in a single query from publicProfiles
            firestore.collection(PUBLIC_PROFILES_COLLECTION)
                .whereIn(FieldPath.documentId(), otherUids.take(30))
                .get()
                .addOnSuccessListener { usersSnapshot ->
                    val profileMap = usersSnapshot.documents.associate { doc ->
                        doc.id to PublicProfile.fromMap(doc.id, doc.data ?: emptyMap())
                    }

                    val enrichedConversations = rawConversations.map { conv ->
                        val otherId = conv.getOtherParticipantId(currentUid)
                        val profile = if (otherId != null) profileMap[otherId] else null
                        if (profile != null) {
                            conv.copy(participantProfiles = listOf(profile))
                        } else {
                            conv
                        }
                    }

                    trySend(enrichedConversations)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "Failed to resolve conversation profiles: ${e.message}")
                    // rawConversations was already emitted, so UI is never stuck
                }
        }

        awaitClose {
            listener.remove()
        }
    }

    override fun observeMessages(conversationId: String, limit: Int): Flow<List<Message>> = callbackFlow {
        val query = firestore.collection(CONVERSATIONS_COLLECTION)
            .document(conversationId)
            .collection(MESSAGES_SUBCOLLECTION)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(limit.toLong())

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error listening to messages for $conversationId: ${error.message}", error)
                close(error)
                return@addSnapshotListener
            }

            if (snapshot == null) {
                close(Exception("Messages snapshot was null for $conversationId"))
                return@addSnapshotListener
            }

            val messages = snapshot.documents.mapNotNull { doc ->
                doc.data?.let { Message.fromMap(it) }
            }

            trySend(messages)
        }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun sendMessage(conversationId: String, content: String): Result<Message> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be authenticated to send messages."))

        val validation = MessageValidator.validateMessageContent(content)
        if (validation.isFailure) {
            return Result.failure(validation.exceptionOrNull()!!)
        }
        val validatedContent = validation.getOrThrow()

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val messageRef = firestore.collection(CONVERSATIONS_COLLECTION)
                    .document(conversationId)
                    .collection(MESSAGES_SUBCOLLECTION)
                    .document()

                val now = System.currentTimeMillis()
                val message = Message(
                    id = messageRef.id,
                    conversationId = conversationId,
                    senderId = currentUid,
                    content = validatedContent,
                    createdAt = now
                )

                val convRef = firestore.collection(CONVERSATIONS_COLLECTION).document(conversationId)

                // Atomic write of message and conversation metadata using merge to avoid NOT_FOUND if document was not yet created
                val batch = firestore.batch()
                batch.set(messageRef, message.toMap())
                batch.set(
                    convRef,
                    mapOf(
                        "id" to conversationId,
                        "lastMessage" to validatedContent,
                        "lastMessageSenderId" to currentUid,
                        "lastMessageAt" to now
                    ),
                    SetOptions.merge()
                )
                batch.commit().await()

                // Create MESSAGE notification for other participant
                try {
                    val convSnapshot = convRef.get().await()
                    @Suppress("UNCHECKED_CAST")
                    val participantIds = (convSnapshot.data?.get("participantIds") as? List<String>) ?: emptyList()
                    val recipientId = participantIds.firstOrNull { it != currentUid }
                    if (recipientId != null) {
                        val senderName = firebaseAuth.currentUser?.displayName ?: "Someone"
                        val notif = Notification(
                            id = "msg_${message.id}",
                            recipientId = recipientId,
                            actorId = currentUid,
                            actorDisplayName = senderName,
                            type = NotificationType.MESSAGE,
                            targetId = conversationId,
                            secondaryTargetId = message.id,
                            messagePreview = validatedContent.take(60),
                            createdAt = now,
                            isRead = false
                        )
                        NotificationRepositoryProvider.instance.createNotification(notif)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to create message notification: ${e.message}")
                }

                Result.success(message)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending message in conversation $conversationId", e)
            Result.failure(e)
        }
    }

    override suspend fun loadOlderMessages(
        conversationId: String,
        beforeCreatedAt: Long,
        limit: Int
    ): Result<List<Message>> {
        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val snapshot = firestore.collection(CONVERSATIONS_COLLECTION)
                    .document(conversationId)
                    .collection(MESSAGES_SUBCOLLECTION)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .startAfter(beforeCreatedAt)
                    .limit(limit.toLong())
                    .get()
                    .await()

                val olderMessages = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { Message.fromMap(it) }
                }.reversed()

                Result.success(olderMessages)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading older messages for $conversationId", e)
            Result.failure(e)
        }
    }
}
