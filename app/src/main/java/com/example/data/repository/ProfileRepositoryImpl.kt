package com.example.data.repository

import android.util.Log
import com.example.domain.model.User
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class ProfileRepositoryImpl(
    private val firestore: FirebaseFirestore
) : ProfileRepository {

    companion object {
        private const val TAG = "ProfileRepositoryImpl"
        private const val DEBUG_TAG = "VOID_PROFILE_DEBUG"
        private const val USERS_COLLECTION = "users"
        private const val PUBLIC_PROFILES_COLLECTION = "publicProfiles"
        private const val FIRESTORE_TIMEOUT_MS = 10_000L
    }

    override suspend fun getUserProfile(uid: String): Result<User?> {
        val docRef = firestore.collection(USERS_COLLECTION).document(uid)

        // Cache first: instant, no network required. Covers the common case of re-viewing a
        // profile that's already been seen this session without waiting on a round trip.
        try {
            val cached = docRef.get(Source.CACHE).await()
            if (cached.exists() && cached.data != null) {
                return Result.success(User.fromMap(cached.data!!))
            }
        } catch (e: Exception) {
            // No cached copy — fall through to a server read below.
        }

        return try {
            val snapshot = withTimeout(FIRESTORE_TIMEOUT_MS) { docRef.get(Source.SERVER).await() }
            if (snapshot.exists() && snapshot.data != null) {
                Result.success(User.fromMap(snapshot.data!!))
            } else {
                Result.success(null)
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Timed out fetching user profile for $uid")
            Result.failure(Exception("This is taking longer than expected. Check your connection and try again."))
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching user profile for $uid: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun updateDisplayName(uid: String, newDisplayName: String): Result<User> {
        return try {
            Log.d(DEBUG_TAG, "ProfileRepository.updateDisplayName() entered for uid: $uid, newDisplayName: '$newDisplayName'")

            val userDocRef = firestore.collection(USERS_COLLECTION).document(uid)
            val publicDocRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(uid)

            val currentSnapshot = userDocRef.get(Source.CACHE).await()
            if (!currentSnapshot.exists() || currentSnapshot.data == null) {
                return Result.failure(IllegalStateException("User profile not found in local cache."))
            }
            val currentUser = User.fromMap(currentSnapshot.data!!)
            val updatedUser = currentUser.copy(
                displayName = newDisplayName,
                displayNameLowercase = newDisplayName.lowercase(java.util.Locale.ROOT)
            )

            Log.d(DEBUG_TAG, "Firestore atomic batch update started")
            val batch = firestore.batch()
            batch.update(
                userDocRef,
                mapOf(
                    "displayName" to newDisplayName,
                    "displayNameLowercase" to newDisplayName.lowercase(java.util.Locale.ROOT)
                )
            )
            batch.set(
                publicDocRef,
                mapOf(
                    "uid" to uid,
                    "displayName" to newDisplayName,
                    "displayNameLowercase" to newDisplayName.lowercase(java.util.Locale.ROOT)
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )

            batch.commit().await()
            Log.d(DEBUG_TAG, "Display name update for $uid committed atomically to users and publicProfiles")

            Result.success(updatedUser)
        } catch (e: Exception) {
            Log.w(DEBUG_TAG, "Firestore update failed: ${e.message}", e)
            Result.failure(e)
        }
    }
}
