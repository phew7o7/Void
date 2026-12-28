package com.example.data.repository

import android.util.Log
import com.example.domain.model.Notification
import com.example.domain.model.NotificationValidator
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class NotificationRepositoryImpl(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth
) : NotificationRepository {

    companion object {
        private const val TAG = "NotificationRepoImpl"
        private const val USERS_COLLECTION = "users"
        private const val NOTIFICATIONS_SUBCOLLECTION = "notifications"
        private const val TIMEOUT_MS = 10_000L
    }

    override fun observeNotifications(limit: Int): Flow<List<Notification>> = callbackFlow {
        val currentUid = firebaseAuth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            close(IllegalStateException("User is not signed in."))
            return@callbackFlow
        }

        val query = firestore.collection(USERS_COLLECTION)
            .document(currentUid)
            .collection(NOTIFICATIONS_SUBCOLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error listening to notifications: ${error.message}", error)
                close(error)
                return@addSnapshotListener
            }

            if (snapshot == null) {
                close(Exception("Notification snapshot was null"))
                return@addSnapshotListener
            }

            if (snapshot.isEmpty) {
                trySend(emptyList())
                return@addSnapshotListener
            }

            val notifications = snapshot.documents.mapNotNull { doc ->
                doc.data?.let { Notification.fromMap(it) }
            }

            trySend(notifications)
        }

        awaitClose {
            listener.remove()
        }
    }

    override fun observeUnreadCount(): Flow<Int> = callbackFlow {
        val currentUid = firebaseAuth.currentUser?.uid
        if (currentUid.isNullOrBlank()) {
            trySend(0)
            close()
            return@callbackFlow
        }

        val query = firestore.collection(USERS_COLLECTION)
            .document(currentUid)
            .collection(NOTIFICATIONS_SUBCOLLECTION)
            .whereEqualTo("isRead", false)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Error listening to unread count: ${error.message}")
                return@addSnapshotListener
            }

            trySend(snapshot?.size() ?: 0)
        }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in."))

        return try {
            withTimeout(TIMEOUT_MS) {
                firestore.collection(USERS_COLLECTION)
                    .document(currentUid)
                    .collection(NOTIFICATIONS_SUBCOLLECTION)
                    .document(notificationId)
                    .update("isRead", true)
                    .await()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error marking notification $notificationId as read", e)
            Result.failure(e)
        }
    }

    override suspend fun markAllAsRead(): Result<Unit> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in."))

        return try {
            withTimeout(TIMEOUT_MS) {
                val unreadSnapshot = firestore.collection(USERS_COLLECTION)
                    .document(currentUid)
                    .collection(NOTIFICATIONS_SUBCOLLECTION)
                    .whereEqualTo("isRead", false)
                    .limit(100)
                    .get()
                    .await()

                if (unreadSnapshot.isEmpty) {
                    return@withTimeout Result.success(Unit)
                }

                val batch = firestore.batch()
                for (doc in unreadSnapshot.documents) {
                    batch.update(doc.reference, "isRead", true)
                }
                batch.commit().await()

                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error marking all notifications as read", e)
            Result.failure(e)
        }
    }

    override suspend fun createNotification(notification: Notification): Result<Unit> {
        val validation = NotificationValidator.validateNotification(notification)
        if (validation.isFailure) {
            return validation
        }

        return try {
            withTimeout(TIMEOUT_MS) {
                firestore.collection(USERS_COLLECTION)
                    .document(notification.recipientId)
                    .collection(NOTIFICATIONS_SUBCOLLECTION)
                    .document(notification.id)
                    .set(notification.toMap(), SetOptions.merge())
                    .await()
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create notification ${notification.id} for recipient ${notification.recipientId}", e)
            Result.failure(e)
        }
    }

    override suspend fun loadOlderNotifications(
        beforeCreatedAt: Long,
        limit: Int
    ): Result<List<Notification>> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in."))

        return try {
            withTimeout(TIMEOUT_MS) {
                val snapshot = firestore.collection(USERS_COLLECTION)
                    .document(currentUid)
                    .collection(NOTIFICATIONS_SUBCOLLECTION)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .startAfter(beforeCreatedAt)
                    .limit(limit.toLong())
                    .get()
                    .await()

                val older = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { Notification.fromMap(it) }
                }

                Result.success(older)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading older notifications", e)
            Result.failure(e)
        }
    }
}
