package com.example.domain.model

data class Post(
    val id: String = "",
    val authorId: String = "",
    val authorDisplayName: String = "",
    val content: String = "",
    val imageUrl: String? = null,
    val mediaAttachments: List<VoidMedia> = emptyList(),
    val createdAt: Long = 0L,
    val likesCount: Long = 0L,
    val commentCount: Long = 0L,
    val isLiked: Boolean = false
) {
    /**
     * Unified media list returning structured [mediaAttachments] when present,
     * or wrapping legacy [imageUrl] into a single [VoidMedia.Image].
     */
    val resolvedMedia: List<VoidMedia>
        get() = when {
            mediaAttachments.isNotEmpty() -> mediaAttachments
            !imageUrl.isNullOrBlank() -> listOf(
                VoidMedia.Image(
                    id = "${id.ifBlank { "post" }}_legacy_0",
                    url = imageUrl,
                    uploadStatus = if (MediaValidator.isSafeRemoteUrl(imageUrl)) {
                        MediaUploadStatus.UPLOADED
                    } else {
                        MediaUploadStatus.LOCAL_PREVIEW
                    },
                    processingStatus = MediaProcessingStatus.READY
                )
            )
            else -> emptyList()
        }

    fun toMap(): Map<String, Any?> {
        val persistedMedia = mediaAttachments
            .filter { it.isRemotePersisted }
            .map { it.toFirestoreMap() }
        val resolvedLegacyImage = imageUrl?.takeIf { MediaValidator.isSafeRemoteUrl(it) }
            ?: mediaAttachments.firstOrNull { it.isRemotePersisted }?.let { first ->
                when (first) {
                    is VoidMedia.Image -> first.url
                    is VoidMedia.Video -> first.thumbnailUrl
                }
            }
        val base = mutableMapOf<String, Any?>(
            "id" to id,
            "authorId" to authorId,
            "authorDisplayName" to authorDisplayName,
            "content" to content,
            "imageUrl" to resolvedLegacyImage,
            "createdAt" to createdAt,
            "likesCount" to likesCount,
            "commentCount" to commentCount
        )
        if (persistedMedia.isNotEmpty()) {
            base["mediaAttachments"] = persistedMedia
        }
        return base
    }

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(id: String, map: Map<String, Any?>, isLiked: Boolean = false): Post {
            val rawAttachments = map["mediaAttachments"] as? List<*>
            val parsedAttachments = rawAttachments
                ?.mapNotNull { entry -> (entry as? Map<String, Any?>)?.let { VoidMedia.fromMap(it) } }
                ?: emptyList()
            return Post(
                id = id,
                authorId = map["authorId"] as? String ?: "",
                authorDisplayName = map["authorDisplayName"] as? String ?: "",
                content = map["content"] as? String ?: "",
                imageUrl = map["imageUrl"] as? String,
                mediaAttachments = parsedAttachments,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: 0L,
                likesCount = (map["likesCount"] as? Number)?.toLong() ?: 0L,
                commentCount = (map["commentCount"] as? Number)?.toLong() ?: 0L,
                isLiked = isLiked
            )
        }
    }
}

data class PostSearchPage(
    val posts: List<Post> = emptyList(),
    val scannedCount: Int = 0,
    val nextCursorCreatedAt: Long? = null,
    val hasMore: Boolean = false
)

