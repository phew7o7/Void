package com.example.data.repository

import android.util.Log
import com.example.core.util.NotificationRepositoryProvider
import com.example.domain.model.Comment
import com.example.domain.model.MediaValidator
import com.example.domain.model.Notification
import com.example.domain.model.NotificationType
import com.example.domain.model.Post
import com.example.domain.model.PostSearchPage
import com.example.domain.model.PostValidator
import com.example.domain.model.VoidMedia
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class PostRepositoryImpl(
    private val firestore: FirebaseFirestore
) : PostRepository {

    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "PostRepositoryImpl"
        private const val POSTS_COLLECTION = "posts"
        private const val LIKES_COLLECTION = "likes"
        private const val COMMENTS_COLLECTION = "comments"
        private const val QUERY_TIMEOUT_MS = 10_000L
    }

    // In-memory cache of liked post IDs per user to ensure instant consistency
    private val userLikedPostIds = ConcurrentHashMap<String, MutableSet<String>>()
    private val inFlightLikeActions = ConcurrentHashMap<String, Boolean>()

    override fun getPosts(currentUserId: String?): Flow<Result<List<Post>>> = callbackFlow {
        val mutableLikes: MutableSet<String>? = if (currentUserId != null) {
            userLikedPostIds.getOrPut(currentUserId) { ConcurrentHashMap.newKeySet() }
        } else {
            null
        }

        var latestDocs: List<com.google.firebase.firestore.DocumentSnapshot> = emptyList()

        fun emitMappedPosts() {
            if (latestDocs.isEmpty() && mutableLikes == null) return
            val posts = latestDocs.mapNotNull { doc ->
                doc.data?.let { data ->
                    val isLiked = currentUserId != null && mutableLikes?.contains(doc.id) == true
                    Post.fromMap(doc.id, data, isLiked = isLiked)
                }
            }
            trySend(Result.success(posts))
        }

        // Setup listener for current user's likes via collectionGroup if user is authenticated
        val likesListener = if (currentUserId != null && mutableLikes != null) {
            try {
                firestore.collectionGroup(LIKES_COLLECTION)
                    .whereEqualTo("uid", currentUserId)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.w(TAG, "collectionGroup likes listener error: ${error.message}")
                            return@addSnapshotListener
                        }
                        if (snapshot != null) {
                            val activeLikes = snapshot.documents.mapNotNull { doc ->
                                doc.reference.parent.parent?.id
                            }
                            mutableLikes.clear()
                            mutableLikes.addAll(activeLikes)
                            if (latestDocs.isNotEmpty()) {
                                emitMappedPosts()
                            }
                        }
                    }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to register collectionGroup likes listener", e)
                null
            }
        } else {
            null
        }

        val query = firestore.collection(POSTS_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)

        val postsListener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error fetching posts", error)
                trySend(Result.failure(error))
                return@addSnapshotListener
            }

            if (snapshot != null) {
                latestDocs = snapshot.documents
                emitMappedPosts()
            }
        }

        awaitClose {
            postsListener.remove()
            likesListener?.remove()
        }
    }

    override suspend fun getPostById(postId: String, currentUserId: String?): Result<Post?> {
        if (postId.isBlank()) {
            return Result.failure(IllegalArgumentException("Post identifier cannot be empty."))
        }

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val postRef = firestore.collection(POSTS_COLLECTION).document(postId)
                val snapshot = postRef.get().await()
                if (!snapshot.exists()) {
                    return@withTimeout Result.success(null)
                }
                val data = snapshot.data ?: return@withTimeout Result.success(null)

                val isLiked = if (!currentUserId.isNullOrBlank()) {
                    val userLikes = userLikedPostIds.getOrPut(currentUserId) { ConcurrentHashMap.newKeySet() }
                    val likeDoc = postRef.collection(LIKES_COLLECTION).document(currentUserId).get().await()
                    val liked = likeDoc.exists()
                    if (liked) userLikes.add(postId) else userLikes.remove(postId)
                    liked
                } else {
                    false
                }

                Result.success(Post.fromMap(snapshot.id, data, isLiked = isLiked))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error loading post $postId", e)
            Result.failure(e)
        }
    }

    override fun observePost(postId: String, currentUserId: String?): Flow<Result<Post?>> = callbackFlow {
        if (postId.isBlank()) {
            trySend(Result.failure(IllegalArgumentException("Post identifier cannot be empty.")))
            close()
            return@callbackFlow
        }

        val postRef = firestore.collection(POSTS_COLLECTION).document(postId)
        val userLikes = if (!currentUserId.isNullOrBlank()) {
            userLikedPostIds.getOrPut(currentUserId) { ConcurrentHashMap.newKeySet() }
        } else {
            null
        }

        var latestData: Map<String, Any>? = null
        var hasPostLoaded = false
        var latestLiked = currentUserId != null && userLikes?.contains(postId) == true

        fun emitCurrent() {
            if (!hasPostLoaded) return
            val data = latestData
            if (data == null) {
                trySend(Result.success(null))
            } else {
                trySend(Result.success(Post.fromMap(postId, data, isLiked = latestLiked)))
            }
        }

        val likeListener = if (!currentUserId.isNullOrBlank()) {
            postRef.collection(LIKES_COLLECTION).document(currentUserId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Like listener error on post $postId: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        latestLiked = snapshot.exists()
                        if (latestLiked) userLikes?.add(postId) else userLikes?.remove(postId)
                        emitCurrent()
                    }
                }
        } else {
            null
        }

        val postListener = postRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error observing post $postId", error)
                trySend(Result.failure(error))
                return@addSnapshotListener
            }
            if (snapshot != null) {
                hasPostLoaded = true
                latestData = if (snapshot.exists()) snapshot.data else null
                emitCurrent()
            }
        }

        awaitClose {
            postListener.remove()
            likeListener?.remove()
        }
    }

    override suspend fun searchRecentPosts(
        query: String,
        currentUserId: String?,
        pageSize: Int,
        cursorCreatedAt: Long?
    ): Result<PostSearchPage> {
        val tokens = query.trim()
            .lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        val boundedLimit = pageSize.coerceIn(1, 40)

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                var firestoreQuery: Query = firestore.collection(POSTS_COLLECTION)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(boundedLimit.toLong())

                if (cursorCreatedAt != null) {
                    firestoreQuery = firestoreQuery.startAfter(cursorCreatedAt)
                }

                val snapshot = firestoreQuery.get().await()
                val activeLikes = if (currentUserId != null) userLikedPostIds[currentUserId] else null

                val fetched = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { data ->
                        val isLiked = activeLikes?.contains(doc.id) == true
                        Post.fromMap(doc.id, data, isLiked = isLiked)
                    }
                }

                val matched = com.example.feature.search.SearchFilterEngine.rankAndFilterPosts(
                    query = query,
                    posts = fetched
                )

                val nextCursor = snapshot.documents.lastOrNull()?.getLong("createdAt")
                    ?: fetched.lastOrNull()?.createdAt
                Result.success(
                    PostSearchPage(
                        posts = matched,
                        scannedCount = fetched.size,
                        nextCursorCreatedAt = nextCursor,
                        hasMore = snapshot.size() == boundedLimit
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error searching recent posts for query '$query'", e)
            Result.failure(e)
        }
    }

    override suspend fun createPost(
        authorId: String,
        authorDisplayName: String,
        content: String
    ): Result<Post> = createPost(authorId, authorDisplayName, content, emptyList())

    override suspend fun createPost(
        authorId: String,
        authorDisplayName: String,
        content: String,
        mediaAttachments: List<VoidMedia>
    ): Result<Post> {
        val contentValidation = PostValidator.validateContent(content)
        if (contentValidation.isFailure) {
            return Result.failure(
                contentValidation.exceptionOrNull() ?: IllegalArgumentException("Invalid post content.")
            )
        }
        val cleanContent = contentValidation.getOrThrow()

        if (mediaAttachments.isNotEmpty()) {
            val mediaValidation = MediaValidator.validateForPostPersistence(mediaAttachments)
            if (mediaValidation.isFailure) {
                return Result.failure(
                    mediaValidation.exceptionOrNull() ?: IllegalArgumentException("Invalid media attachments.")
                )
            }
        }

        return try {
            val postId = UUID.randomUUID().toString()
            val primaryImage = mediaAttachments.firstOrNull()?.let { first ->
                when (first) {
                    is VoidMedia.Image -> first.url
                    is VoidMedia.Video -> first.thumbnailUrl
                }
            }
            val post = Post(
                id = postId,
                authorId = authorId,
                authorDisplayName = authorDisplayName,
                content = cleanContent,
                imageUrl = primaryImage,
                mediaAttachments = mediaAttachments,
                createdAt = System.currentTimeMillis(),
                likesCount = 0L,
                commentCount = 0L,
                isLiked = false
            )

            val docRef = firestore.collection(POSTS_COLLECTION).document(postId)
            withTimeout(QUERY_TIMEOUT_MS) {
                docRef.set(post.toMap()).await()
            }
            Result.success(post)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create post", e)
            Result.failure(e)
        }
    }

    override suspend fun likePost(postId: String, userId: String): Result<Unit> {
        val actionKey = "$postId:$userId"
        if (inFlightLikeActions.putIfAbsent(actionKey, true) != null) {
            return Result.success(Unit)
        }

        val userLikes = userLikedPostIds.getOrPut(userId) { ConcurrentHashMap.newKeySet() }
        if (userLikes.contains(postId)) {
            inFlightLikeActions.remove(actionKey)
            return Result.success(Unit)
        }

        userLikes.add(postId)
        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val postRef = firestore.collection(POSTS_COLLECTION).document(postId)
                val likeRef = postRef.collection(LIKES_COLLECTION).document(userId)

                val likeData = mapOf(
                    "uid" to userId,
                    "createdAt" to System.currentTimeMillis()
                )

                val batch = firestore.batch()
                batch.set(likeRef, likeData)
                batch.update(postRef, "likesCount", FieldValue.increment(1))
                batch.commit().await()

                // Fire LIKE notification safely with deterministic ID to avoid duplicates
                scope.launch {
                    try {
                        val postSnap = postRef.get().await()
                        val authorId = postSnap.getString("authorId")
                        val contentPreview = postSnap.getString("content")?.take(60)
                        if (authorId != null && authorId != userId) {
                            val authName = FirebaseAuth.getInstance().currentUser?.displayName?.takeIf { it.isNotBlank() }
                            val profileName = if (authName == null) {
                                firestore.collection("publicProfiles").document(userId).get().await()
                                    .getString("displayName")?.takeIf { it.isNotBlank() }
                            } else {
                                null
                            }
                            val actorDisplayName = authName ?: profileName ?: "Someone"
                            val notif = Notification(
                                id = "like_${userId}_${postId}",
                                recipientId = authorId,
                                actorId = userId,
                                actorDisplayName = actorDisplayName,
                                type = NotificationType.LIKE,
                                targetId = postId,
                                messagePreview = contentPreview,
                                createdAt = System.currentTimeMillis()
                            )
                            NotificationRepositoryProvider.instance.createNotification(notif)
                        }
                    } catch (ne: CancellationException) {
                        throw ne
                    } catch (ne: Exception) {
                        Log.w(TAG, "Failed to dispatch LIKE notification for post $postId", ne)
                    }
                }

                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            userLikes.remove(postId)
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error liking post $postId", e)
            userLikes.remove(postId)
            Result.failure(e)
        } finally {
            inFlightLikeActions.remove(actionKey)
        }
    }

    override suspend fun unlikePost(postId: String, userId: String): Result<Unit> {
        val actionKey = "$postId:$userId"
        if (inFlightLikeActions.putIfAbsent(actionKey, true) != null) {
            return Result.success(Unit)
        }

        val userLikes = userLikedPostIds.getOrPut(userId) { ConcurrentHashMap.newKeySet() }
        if (!userLikes.contains(postId)) {
            inFlightLikeActions.remove(actionKey)
            return Result.success(Unit)
        }

        userLikes.remove(postId)
        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val postRef = firestore.collection(POSTS_COLLECTION).document(postId)
                val likeRef = postRef.collection(LIKES_COLLECTION).document(userId)

                val batch = firestore.batch()
                batch.delete(likeRef)
                batch.update(postRef, "likesCount", FieldValue.increment(-1))
                batch.commit().await()
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            userLikes.add(postId)
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error unliking post $postId", e)
            userLikes.add(postId)
            Result.failure(e)
        } finally {
            inFlightLikeActions.remove(actionKey)
        }
    }

    override fun getComments(postId: String): Flow<Result<List<Comment>>> = getComments(postId, limit = 50)

    override fun getComments(postId: String, limit: Int): Flow<Result<List<Comment>>> = callbackFlow {
        val boundedLimit = limit.coerceIn(1, 200)
        val query = firestore.collection(POSTS_COLLECTION)
            .document(postId)
            .collection(COMMENTS_COLLECTION)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(boundedLimit.toLong())

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error fetching comments for post $postId", error)
                trySend(Result.failure(error))
                return@addSnapshotListener
            }

            if (snapshot != null) {
                val comments = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { data -> Comment.fromMap(doc.id, data) }
                }
                trySend(Result.success(comments))
            }
        }

        awaitClose {
            listener.remove()
        }
    }

    override suspend fun refreshComments(postId: String, limit: Int): Result<List<Comment>> {
        val boundedLimit = limit.coerceIn(1, 200)
        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val snapshot = firestore.collection(POSTS_COLLECTION)
                    .document(postId)
                    .collection(COMMENTS_COLLECTION)
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .limit(boundedLimit.toLong())
                    .get()
                    .await()

                val comments = snapshot.documents.mapNotNull { doc ->
                    doc.data?.let { data -> Comment.fromMap(doc.id, data) }
                }
                Result.success(comments)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh comments for post $postId", e)
            Result.failure(e)
        }
    }

    override suspend fun createComment(
        postId: String,
        authorId: String,
        authorDisplayName: String,
        content: String,
        parentCommentId: String?
    ): Result<Comment> {
        val validation = com.example.domain.model.CommentValidator.validateContent(content)
        if (validation.isFailure) {
            return Result.failure(
                validation.exceptionOrNull() ?: IllegalArgumentException("Invalid comment content.")
            )
        }
        val cleanContent = validation.getOrThrow()

        return try {
            withTimeout(QUERY_TIMEOUT_MS) {
                val postRef = firestore.collection(POSTS_COLLECTION).document(postId)

                // Enforce 1-level nesting invariant if replying
                var parentAuthorId: String? = null
                if (!parentCommentId.isNullOrBlank()) {
                    val parentSnap = postRef.collection(COMMENTS_COLLECTION)
                        .document(parentCommentId)
                        .get()
                        .await()
                    if (!parentSnap.exists()) {
                        return@withTimeout Result.failure(
                            IllegalArgumentException("The parent comment is no longer available.")
                        )
                    }
                    val grandparentId = parentSnap.getString("parentCommentId")
                    if (!grandparentId.isNullOrBlank()) {
                        return@withTimeout Result.failure(
                            IllegalArgumentException("Replies support 1 nesting level only.")
                        )
                    }
                    parentAuthorId = parentSnap.getString("authorId")
                }

                val commentId = UUID.randomUUID().toString()
                val comment = Comment(
                    id = commentId,
                    postId = postId,
                    parentCommentId = parentCommentId?.takeIf { it.isNotBlank() },
                    authorId = authorId,
                    authorDisplayName = authorDisplayName,
                    content = cleanContent,
                    createdAt = System.currentTimeMillis()
                )

                val commentRef = postRef.collection(COMMENTS_COLLECTION).document(commentId)
                val batch = firestore.batch()
                batch.set(commentRef, comment.toMap())
                batch.update(postRef, "commentCount", FieldValue.increment(1))
                batch.commit().await()

                // Dispatch deterministic notification cleanly without failing comment submission
                scope.launch {
                    try {
                        if (comment.parentCommentId == null) {
                            val postSnap = postRef.get().await()
                            val postAuthorId = postSnap.getString("authorId")
                            if (postAuthorId != null && postAuthorId != authorId) {
                                val notif = Notification(
                                    id = "comment_${authorId}_${commentId}",
                                    recipientId = postAuthorId,
                                    actorId = authorId,
                                    actorDisplayName = authorDisplayName,
                                    type = NotificationType.COMMENT,
                                    targetId = postId,
                                    secondaryTargetId = commentId,
                                    messagePreview = cleanContent.take(60),
                                    createdAt = comment.createdAt
                                )
                                NotificationRepositoryProvider.instance.createNotification(notif)
                            }
                        } else if (parentAuthorId != null && parentAuthorId != authorId) {
                            val notif = Notification(
                                id = "reply_${authorId}_${commentId}",
                                recipientId = parentAuthorId,
                                actorId = authorId,
                                actorDisplayName = authorDisplayName,
                                type = NotificationType.REPLY,
                                targetId = postId,
                                secondaryTargetId = commentId,
                                messagePreview = cleanContent.take(60),
                                createdAt = comment.createdAt
                            )
                            NotificationRepositoryProvider.instance.createNotification(notif)
                        }
                    } catch (ne: CancellationException) {
                        throw ne
                    } catch (ne: Exception) {
                        Log.w(TAG, "Failed to dispatch notification for comment $commentId", ne)
                    }
                }

                Result.success(comment)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create comment", e)
            Result.failure(e)
        }
    }
}
