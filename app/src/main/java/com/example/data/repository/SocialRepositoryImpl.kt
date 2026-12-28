package com.example.data.repository

import android.util.Log
import com.example.core.util.NotificationRepositoryProvider
import com.example.domain.model.FollowValidator
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.PublicProfile
import com.example.domain.model.PublicProfileSearchPage
import com.example.domain.model.SocialGraphPage
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

class SocialRepositoryImpl(
    private val firestore: FirebaseFirestore
) : SocialRepository {

    companion object {
        private const val TAG = "SocialRepositoryImpl"
        private const val USERS_COLLECTION = "users"
        private const val PUBLIC_PROFILES_COLLECTION = "publicProfiles"
        private const val FOLLOWERS_SUBCOLLECTION = "followers"
        private const val FOLLOWING_SUBCOLLECTION = "following"
        private const val QUERY_TIMEOUT_MS = 10_000L
    }

    private val inFlightFollowActions = ConcurrentHashMap<String, Boolean>()

    override suspend fun searchUsers(query: String, currentUserId: String?): Result<List<PublicProfile>> {
        val normalized = FollowValidator.normalizeSearchQuery(query)
        if (normalized.isBlank()) {
            return Result.success(emptyList())
        }

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val primaryQuery = firestore.collection(PUBLIC_PROFILES_COLLECTION)
                    .whereGreaterThanOrEqualTo("displayNameLowercase", normalized)
                    .whereLessThanOrEqualTo("displayNameLowercase", normalized + "\uf8ff")
                    .limit(20)

                val snapshot = primaryQuery.get().await()
                val profiles = mutableListOf<PublicProfile>()

                if (!snapshot.isEmpty) {
                    for (doc in snapshot.documents) {
                        doc.data?.let { data ->
                            profiles.add(PublicProfile.fromMap(doc.id, data))
                        }
                    }
                } else {
                    val fallbackQuery = firestore.collection(PUBLIC_PROFILES_COLLECTION)
                        .whereGreaterThanOrEqualTo("displayName", query.trim())
                        .whereLessThanOrEqualTo("displayName", query.trim() + "\uf8ff")
                        .limit(20)

                    val fallbackSnapshot = fallbackQuery.get().await()
                    for (doc in fallbackSnapshot.documents) {
                        doc.data?.let { data ->
                            profiles.add(PublicProfile.fromMap(doc.id, data))
                        }
                    }
                }

                Result.success(profiles)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error searching users for query '$query'", e)
            Result.failure(e)
        }
    }

    override suspend fun searchUsersPage(
        query: String,
        currentUserId: String?,
        pageSize: Int,
        cursorDisplayNameLowercase: String?
    ): Result<PublicProfileSearchPage> {
        val tokens = com.example.feature.search.SearchFilterEngine.tokenize(query)
        val primaryPrefix = tokens.firstOrNull().orEmpty()
        val normalizedFull = com.example.feature.search.SearchFilterEngine.normalizeQuery(query)
        if (primaryPrefix.isBlank() || normalizedFull.isBlank()) {
            return Result.success(PublicProfileSearchPage())
        }
        val boundedLimit = pageSize.coerceIn(1, 25)

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                var primaryQuery: Query = firestore.collection(PUBLIC_PROFILES_COLLECTION)
                    .orderBy("displayNameLowercase", Query.Direction.ASCENDING)
                    .whereGreaterThanOrEqualTo("displayNameLowercase", primaryPrefix)
                    .whereLessThanOrEqualTo("displayNameLowercase", primaryPrefix + "\uf8ff")
                    .limit(boundedLimit.toLong())

                if (!cursorDisplayNameLowercase.isNullOrBlank()) {
                    primaryQuery = primaryQuery.startAfter(cursorDisplayNameLowercase)
                }

                val snapshot = primaryQuery.get().await()
                val rawProfiles = mutableListOf<PublicProfile>()

                if (!snapshot.isEmpty) {
                    for (doc in snapshot.documents) {
                        doc.data?.let { data ->
                            val parsed = PublicProfile.fromMap(doc.id, data)
                            if (parsed.uid.isNotBlank() && parsed.displayName.isNotBlank()) {
                                rawProfiles.add(parsed)
                            }
                        }
                    }
                    val ranked = com.example.feature.search.SearchFilterEngine.rankAndFilterPeople(
                        query = normalizedFull,
                        profiles = rawProfiles
                    )
                    val lastCursor = snapshot.documents.lastOrNull()?.getString("displayNameLowercase")
                        ?: rawProfiles.lastOrNull()?.displayNameLowercase
                    Result.success(
                        PublicProfileSearchPage(
                            users = ranked,
                            nextCursor = lastCursor,
                            hasMore = snapshot.size() == boundedLimit
                        )
                    )
                } else if (cursorDisplayNameLowercase == null) {
                    val fallbackQuery = firestore.collection(PUBLIC_PROFILES_COLLECTION)
                        .orderBy("displayName", Query.Direction.ASCENDING)
                        .whereGreaterThanOrEqualTo("displayName", normalizedFull)
                        .whereLessThanOrEqualTo("displayName", normalizedFull + "\uf8ff")
                        .limit(boundedLimit.toLong())

                    val fallbackSnapshot = fallbackQuery.get().await()
                    for (doc in fallbackSnapshot.documents) {
                        doc.data?.let { data ->
                            val parsed = PublicProfile.fromMap(doc.id, data)
                            if (parsed.uid.isNotBlank() && parsed.displayName.isNotBlank()) {
                                rawProfiles.add(parsed)
                            }
                        }
                    }
                    val rankedFallback = com.example.feature.search.SearchFilterEngine.rankAndFilterPeople(
                        query = normalizedFull,
                        profiles = rawProfiles
                    )
                    Result.success(
                        PublicProfileSearchPage(
                            users = rankedFallback,
                            nextCursor = null,
                            hasMore = false
                        )
                    )
                } else {
                    Result.success(PublicProfileSearchPage())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error searching users page for query '$query'", e)
            Result.failure(e)
        }
    }

    override suspend fun getSuggestedPublicProfiles(
        currentUserId: String?,
        limit: Int
    ): Result<List<PublicProfile>> {
        val boundedLimit = limit.coerceIn(1, 15)
        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val snapshot = firestore.collection(PUBLIC_PROFILES_COLLECTION)
                    .orderBy("followersCount", Query.Direction.DESCENDING)
                    .limit(boundedLimit.toLong())
                    .get()
                    .await()

                val profiles = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { data ->
                        val parsed = PublicProfile.fromMap(doc.id, data)
                        if (parsed.uid.isNotBlank() &&
                            parsed.displayName.isNotBlank() &&
                            parsed.uid != currentUserId
                        ) {
                            parsed
                        } else {
                            null
                        }
                    }
                }
                Result.success(profiles)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching suggested public profiles", e)
            Result.failure(e)
        }
    }

    override suspend fun getPublicProfile(targetUserId: String, currentUserId: String?): Result<PublicProfile> {
        return try {
            val docRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(targetUserId)

            val snapshot = try {
                docRef.get(Source.CACHE).await().takeIf { it.exists() && it.data != null }
                    ?: withTimeout(QUERY_TIMEOUT_MS) { docRef.get(Source.SERVER).await() }
            } catch (e: Exception) {
                withTimeout(QUERY_TIMEOUT_MS) { docRef.get(Source.SERVER).await() }
            }

            val data = snapshot.data ?: return Result.failure(NoSuchElementException("User not found."))

            var isFollowing = false
            if (currentUserId != null && currentUserId != targetUserId) {
                try {
                    val followerDoc = firestore.collection(USERS_COLLECTION)
                        .document(targetUserId)
                        .collection(FOLLOWERS_SUBCOLLECTION)
                        .document(currentUserId)
                        .get()
                        .await()
                    isFollowing = followerDoc.exists()
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to check initial follow status for $targetUserId", e)
                }
            }

            Result.success(PublicProfile.fromMap(targetUserId, data, isFollowing = isFollowing))
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching public profile for $targetUserId", e)
            Result.failure(e)
        }
    }

    override fun observeFollowState(currentUserId: String, targetUserId: String): Flow<Boolean> = callbackFlow {
        if (currentUserId.isBlank() || targetUserId.isBlank() || currentUserId == targetUserId) {
            trySend(false)
            close()
            return@callbackFlow
        }

        val ref = firestore.collection(USERS_COLLECTION)
            .document(targetUserId)
            .collection(FOLLOWERS_SUBCOLLECTION)
            .document(currentUserId)

        val listener = ref.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Error observing follow state: ${error.message}")
                return@addSnapshotListener
            }
            trySend(snapshot?.exists() == true)
        }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun followUser(currentUserId: String, targetUserId: String): Result<Unit> {
        val validation = FollowValidator.validateFollow(currentUserId, targetUserId)
        if (validation.isFailure) {
            return validation
        }

        val actionKey = "$currentUserId:$targetUserId"
        if (inFlightFollowActions.putIfAbsent(actionKey, true) != null) {
            return Result.success(Unit)
        }

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val followerRef = firestore.collection(USERS_COLLECTION)
                    .document(targetUserId)
                    .collection(FOLLOWERS_SUBCOLLECTION)
                    .document(currentUserId)

                val followingRef = firestore.collection(USERS_COLLECTION)
                    .document(currentUserId)
                    .collection(FOLLOWING_SUBCOLLECTION)
                    .document(targetUserId)

                val targetPublicRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(targetUserId)
                val currentPublicRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(currentUserId)

                var actorDisplayName = ""
                val timestamp = System.currentTimeMillis()

                firestore.runTransaction { transaction ->
                    val followerDoc = transaction.get(followerRef)
                    if (followerDoc.exists()) {
                        return@runTransaction
                    }

                    val targetPublicDoc = transaction.get(targetPublicRef)
                    val currentPublicDoc = transaction.get(currentPublicRef)

                    val targetFollowers = (targetPublicDoc.getLong("followersCount") ?: 0L) + 1
                    val currentFollowing = (currentPublicDoc.getLong("followingCount") ?: 0L) + 1

                    val targetDisplayName = targetPublicDoc.getString("displayName") ?: ""
                    val currentDisplayName = currentPublicDoc.getString("displayName") ?: ""
                    actorDisplayName = currentDisplayName

                    val followerData = mapOf(
                        "uid" to currentUserId,
                        "displayName" to currentDisplayName,
                        "createdAt" to timestamp
                    )
                    val followingData = mapOf(
                        "uid" to targetUserId,
                        "displayName" to targetDisplayName,
                        "createdAt" to timestamp
                    )

                    transaction.set(followerRef, followerData)
                    transaction.set(followingRef, followingData)
                    transaction.update(targetPublicRef, "followersCount", targetFollowers)
                    transaction.update(currentPublicRef, "followingCount", currentFollowing)
                }.await()

                if (actorDisplayName.isNotBlank() || currentUserId != targetUserId) {
                    try {
                        val notif = Notification(
                            id = "follow_${currentUserId}_${targetUserId}",
                            recipientId = targetUserId,
                            actorId = currentUserId,
                            actorDisplayName = actorDisplayName.ifBlank { "Someone" },
                            type = NotificationType.FOLLOW,
                            targetId = currentUserId,
                            createdAt = timestamp,
                            isRead = false
                        )
                        NotificationRepositoryProvider.instance.createNotification(notif)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to create follow notification: ${e.message}")
                    }
                }

                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to follow user $targetUserId", e)
            Result.failure(e)
        } finally {
            inFlightFollowActions.remove(actionKey)
        }
    }

    override suspend fun unfollowUser(currentUserId: String, targetUserId: String): Result<Unit> {
        val validation = FollowValidator.validateFollow(currentUserId, targetUserId)
        if (validation.isFailure) {
            return validation
        }

        val actionKey = "$currentUserId:$targetUserId"
        if (inFlightFollowActions.putIfAbsent(actionKey, true) != null) {
            return Result.success(Unit)
        }

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val followerRef = firestore.collection(USERS_COLLECTION)
                    .document(targetUserId)
                    .collection(FOLLOWERS_SUBCOLLECTION)
                    .document(currentUserId)

                val followingRef = firestore.collection(USERS_COLLECTION)
                    .document(currentUserId)
                    .collection(FOLLOWING_SUBCOLLECTION)
                    .document(targetUserId)

                val targetPublicRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(targetUserId)
                val currentPublicRef = firestore.collection(PUBLIC_PROFILES_COLLECTION).document(currentUserId)

                firestore.runTransaction { transaction ->
                    val followerDoc = transaction.get(followerRef)
                    if (!followerDoc.exists()) {
                        return@runTransaction
                    }

                    val targetPublicDoc = transaction.get(targetPublicRef)
                    val currentPublicDoc = transaction.get(currentPublicRef)

                    val targetFollowers = ((targetPublicDoc.getLong("followersCount") ?: 0L) - 1).coerceAtLeast(0)
                    val currentFollowing = ((currentPublicDoc.getLong("followingCount") ?: 0L) - 1).coerceAtLeast(0)

                    transaction.delete(followerRef)
                    transaction.delete(followingRef)
                    transaction.update(targetPublicRef, "followersCount", targetFollowers)
                    transaction.update(currentPublicRef, "followingCount", currentFollowing)
                }.await()

                Result.success(Unit)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to unfollow user $targetUserId", e)
            Result.failure(e)
        } finally {
            inFlightFollowActions.remove(actionKey)
        }
    }

    override suspend fun loadFollowersPage(
        targetUserId: String,
        currentUserId: String?,
        pageSize: Int,
        lastCreatedAt: Long?
    ): Result<SocialGraphPage> {
        return loadRelationshipPage(
            subcollection = FOLLOWERS_SUBCOLLECTION,
            targetUserId = targetUserId,
            currentUserId = currentUserId,
            pageSize = pageSize,
            lastCreatedAt = lastCreatedAt
        )
    }

    override suspend fun loadFollowingPage(
        targetUserId: String,
        currentUserId: String?,
        pageSize: Int,
        lastCreatedAt: Long?
    ): Result<SocialGraphPage> {
        return loadRelationshipPage(
            subcollection = FOLLOWING_SUBCOLLECTION,
            targetUserId = targetUserId,
            currentUserId = currentUserId,
            pageSize = pageSize,
            lastCreatedAt = lastCreatedAt
        )
    }

    private suspend fun loadRelationshipPage(
        subcollection: String,
        targetUserId: String,
        currentUserId: String?,
        pageSize: Int,
        lastCreatedAt: Long?
    ): Result<SocialGraphPage> {
        if (targetUserId.isBlank()) {
            return Result.failure(IllegalArgumentException("Target user ID cannot be blank."))
        }

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                var query: Query = firestore.collection(USERS_COLLECTION)
                    .document(targetUserId)
                    .collection(subcollection)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(pageSize.toLong())

                if (lastCreatedAt != null) {
                    query = query.startAfter(lastCreatedAt)
                }

                val snapshot = query.get().await()
                if (snapshot.isEmpty) {
                    return@withTimeout Result.success(
                        SocialGraphPage(
                            users = emptyList(),
                            nextCursor = null,
                            hasMore = false
                        )
                    )
                }

                val uids = snapshot.documents.map { doc ->
                    doc.getString("uid") ?: doc.id
                }.distinct()

                // Batch resolve user documents in a single query (FieldPath.documentId() whereIn)
                val userMap = mutableMapOf<String, Map<String, Any?>>()
                if (uids.isNotEmpty()) {
                    val usersSnapshot = firestore.collection(PUBLIC_PROFILES_COLLECTION)
                        .whereIn(FieldPath.documentId(), uids.take(30))
                        .get()
                        .await()

                    for (doc in usersSnapshot.documents) {
                        doc.data?.let { data ->
                            userMap[doc.id] = data
                        }
                    }
                }

                // Batch resolve follow statuses relative to current authenticated user
                val followingSet = mutableSetOf<String>()
                if (currentUserId != null && uids.isNotEmpty()) {
                    try {
                        val followingSnapshot = firestore.collection(USERS_COLLECTION)
                            .document(currentUserId)
                            .collection(FOLLOWING_SUBCOLLECTION)
                            .whereIn(FieldPath.documentId(), uids.take(30))
                            .get()
                            .await()

                        for (doc in followingSnapshot.documents) {
                            followingSet.add(doc.id)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to resolve batch follow statuses: ${e.message}")
                    }
                }

                // Map results preserving relationship query order
                val profiles = mutableListOf<PublicProfile>()
                for (doc in snapshot.documents) {
                    val uid = doc.getString("uid") ?: doc.id
                    val userData = userMap[uid]
                    val isFollowing = followingSet.contains(uid)
                    if (userData != null) {
                        profiles.add(PublicProfile.fromMap(uid, userData, isFollowing = isFollowing))
                    } else {
                        val fallbackName = doc.getString("displayName") ?: "User"
                        profiles.add(PublicProfile(uid = uid, displayName = fallbackName, isFollowing = isFollowing))
                    }
                }

                val nextCursor = snapshot.documents.lastOrNull()?.getLong("createdAt")
                val hasMore = snapshot.size() == pageSize

                Result.success(
                    SocialGraphPage(
                        users = profiles,
                        nextCursor = nextCursor,
                        hasMore = hasMore
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading $subcollection page for user $targetUserId", e)
            Result.failure(e)
        }
    }
}
