package com.example.data.repository

import android.util.Log
import com.example.domain.model.FcmToken
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.security.MessageDigest

class FcmTokenRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val firebaseMessaging: FirebaseMessaging = FirebaseMessaging.getInstance()
) : FcmTokenRepository {

    companion object {
        private const val TAG = "FcmTokenRepoImpl"
        private const val USERS_COLLECTION = "users"
        private const val FCM_TOKENS_SUBCOLLECTION = "fcmTokens"
        private const val TIMEOUT_MS = 10_000L
    }

    private fun tokenDocId(token: String): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val digest = md.digest(token.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            token.filter { it.isLetterOrDigit() }.take(64)
        }
    }

    override suspend fun registerToken(userId: String, token: String): Result<Unit> {
        if (userId.isBlank() || token.isBlank()) {
            return Result.failure(IllegalArgumentException("userId and token must be non-blank."))
        }

        return try {
            withTimeout(TIMEOUT_MS) {
                val docId = tokenDocId(token)
                val now = System.currentTimeMillis()
                val fcmToken = FcmToken(
                    token = token,
                    platform = "android",
                    createdAt = now,
                    updatedAt = now
                )

                firestore.collection(USERS_COLLECTION)
                    .document(userId)
                    .collection(FCM_TOKENS_SUBCOLLECTION)
                    .document(docId)
                    .set(fcmToken.toMap(), SetOptions.merge())
                    .await()

                Log.d(TAG, "Successfully registered FCM token for user $userId (doc: $docId)")
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register FCM token for user $userId: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun unregisterToken(userId: String, token: String): Result<Unit> {
        if (userId.isBlank() || token.isBlank()) {
            return Result.failure(IllegalArgumentException("userId and token must be non-blank."))
        }

        return try {
            withTimeout(TIMEOUT_MS) {
                val docId = tokenDocId(token)
                firestore.collection(USERS_COLLECTION)
                    .document(userId)
                    .collection(FCM_TOKENS_SUBCOLLECTION)
                    .document(docId)
                    .delete()
                    .await()

                Log.d(TAG, "Successfully unregistered FCM token for user $userId")
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unregister FCM token for user $userId: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun fetchAndSyncCurrentToken(userId: String): Result<String> {
        if (userId.isBlank()) {
            return Result.failure(IllegalArgumentException("User ID cannot be blank."))
        }

        return try {
            val token = firebaseMessaging.token.await()
            if (token.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Retrieved FCM token was null or blank."))
            }

            val registration = registerToken(userId, token)
            if (registration.isFailure) {
                return Result.failure(
                    registration.exceptionOrNull() ?: IllegalStateException("Failed to register FCM token.")
                )
            }
            Result.success(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Log.w(TAG, "FCM registration unavailable for user $userId: ${e.message}")
            Result.failure(e)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch and sync current FCM token for user $userId: ${e.message}")
            Result.failure(e)
        }
    }
}
