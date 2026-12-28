package com.example.domain.model

import kotlin.math.abs

enum class MediaType {
    IMAGE,
    VIDEO
}

enum class MediaUploadStatus {
    LOCAL_PREVIEW,
    UPLOADING,
    UPLOADED,
    FAILED,
    CANCELED
}

enum class MediaProcessingStatus {
    NONE,
    PENDING,
    READY,
    FAILED
}

data class MediaDimensions(
    val width: Int = 0,
    val height: Int = 0
) {
    val isKnown: Boolean
        get() = width > 0 && height > 0

    val rawAspectRatio: Float?
        get() = if (width > 0 && height > 0) width.toFloat() / height.toFloat() else null

    /**
     * Aspect ratio clamped for balanced feed preview layout without distortion or excessive height.
     */
    fun constrainedAspectRatio(minRatio: Float = 0.6f, maxRatio: Float = 2.0f, defaultRatio: Float = 4f / 3f): Float {
        val natural = rawAspectRatio ?: return defaultRatio
        return natural.coerceIn(minRatio, maxRatio)
    }

    fun formatLabel(): String? {
        return if (isKnown) "${width}x${height}" else null
    }

    fun toMap(): Map<String, Any> {
        return mapOf(
            "width" to width,
            "height" to height
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>?): MediaDimensions {
            if (map == null) return MediaDimensions()
            val w = (map["width"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val h = (map["height"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            return MediaDimensions(width = w, height = h)
        }
    }
}

sealed interface VoidMedia {
    val id: String
    val type: MediaType
    val url: String?
    val thumbnailUrl: String?
    val localUriString: String?
    val dimensions: MediaDimensions
    val mimeType: String?
    val byteSizeBytes: Long
    val altText: String?
    val uploadStatus: MediaUploadStatus
    val processingStatus: MediaProcessingStatus
    val uploadProgress: Float
    val errorMessage: String?

    val isRemotePersisted: Boolean
        get() = uploadStatus == MediaUploadStatus.UPLOADED && MediaValidator.isSafeRemoteUrl(url)

    val canRetry: Boolean
        get() = (uploadStatus == MediaUploadStatus.FAILED || uploadStatus == MediaUploadStatus.CANCELED) &&
            !localUriString.isNullOrBlank()

    /**
     * Best source model for display (prefers local preview while composing if remote URL not yet ready).
     */
    fun displayModel(): String? = url?.takeIf { it.isNotBlank() } ?: localUriString?.takeIf { it.isNotBlank() }

    /**
     * Best thumbnail/poster source model.
     */
    fun thumbnailModel(): String? = thumbnailUrl?.takeIf { it.isNotBlank() } ?: displayModel()

    /**
     * Safe metadata-only Firestore representation. Never writes local URIs or transient upload progress.
     */
    fun toFirestoreMap(): Map<String, Any?>

    data class Image(
        override val id: String,
        override val url: String? = null,
        override val thumbnailUrl: String? = null,
        override val localUriString: String? = null,
        override val dimensions: MediaDimensions = MediaDimensions(),
        override val mimeType: String? = null,
        override val byteSizeBytes: Long = 0L,
        override val altText: String? = null,
        override val uploadStatus: MediaUploadStatus = MediaUploadStatus.LOCAL_PREVIEW,
        override val processingStatus: MediaProcessingStatus = MediaProcessingStatus.NONE,
        override val uploadProgress: Float = 0f,
        override val errorMessage: String? = null
    ) : VoidMedia {
        override val type: MediaType = MediaType.IMAGE

        override fun toFirestoreMap(): Map<String, Any?> {
            return mapOf(
                "id" to id,
                "type" to MediaType.IMAGE.name,
                "url" to url,
                "thumbnailUrl" to thumbnailUrl,
                "width" to dimensions.width,
                "height" to dimensions.height,
                "aspectRatio" to dimensions.rawAspectRatio,
                "mimeType" to mimeType,
                "byteSizeBytes" to byteSizeBytes,
                "altText" to altText,
                "uploadStatus" to uploadStatus.name,
                "processingStatus" to processingStatus.name
            )
        }
    }

    data class Video(
        override val id: String,
        override val url: String? = null,
        override val thumbnailUrl: String? = null,
        override val localUriString: String? = null,
        override val dimensions: MediaDimensions = MediaDimensions(),
        override val mimeType: String? = null,
        override val byteSizeBytes: Long = 0L,
        val durationMs: Long = 0L,
        override val altText: String? = null,
        override val uploadStatus: MediaUploadStatus = MediaUploadStatus.LOCAL_PREVIEW,
        override val processingStatus: MediaProcessingStatus = MediaProcessingStatus.NONE,
        override val uploadProgress: Float = 0f,
        override val errorMessage: String? = null
    ) : VoidMedia {
        override val type: MediaType = MediaType.VIDEO

        fun formattedDuration(): String? {
            if (durationMs <= 0L) return null
            val totalSeconds = (durationMs / 1000L).coerceAtLeast(1L)
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            return "%d:%02d".format(mins, secs)
        }

        override fun toFirestoreMap(): Map<String, Any?> {
            return mapOf(
                "id" to id,
                "type" to MediaType.VIDEO.name,
                "url" to url,
                "thumbnailUrl" to thumbnailUrl,
                "width" to dimensions.width,
                "height" to dimensions.height,
                "aspectRatio" to dimensions.rawAspectRatio,
                "mimeType" to mimeType,
                "byteSizeBytes" to byteSizeBytes,
                "durationMs" to durationMs,
                "altText" to altText,
                "uploadStatus" to uploadStatus.name,
                "processingStatus" to processingStatus.name
            )
        }
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): VoidMedia? {
            val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: return null
            val typeStr = (map["type"] as? String)?.uppercase() ?: MediaType.IMAGE.name
            val mediaType = runCatching { MediaType.valueOf(typeStr) }.getOrDefault(MediaType.IMAGE)

            val url = (map["url"] as? String)?.takeIf { MediaValidator.isSafeRemoteUrl(it) }
            val thumbnailUrl = (map["thumbnailUrl"] as? String)?.takeIf { MediaValidator.isSafeRemoteUrl(it) }

            val width = (map["width"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val height = (map["height"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            val ratio = (map["aspectRatio"] as? Number)?.toFloat()
            val resolvedDimensions = when {
                width > 0 && height > 0 -> MediaDimensions(width, height)
                ratio != null && ratio > 0.05f && abs(ratio) < 20f -> {
                    val syntheticW = 1000
                    val syntheticH = (1000f / ratio).toInt().coerceAtLeast(1)
                    MediaDimensions(syntheticW, syntheticH)
                }
                else -> MediaDimensions()
            }

            val mimeType = map["mimeType"] as? String
            val byteSize = (map["byteSizeBytes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
            val altText = map["altText"] as? String
            val uploadStatus = runCatching {
                MediaUploadStatus.valueOf((map["uploadStatus"] as? String)?.uppercase() ?: MediaUploadStatus.UPLOADED.name)
            }.getOrDefault(if (url != null) MediaUploadStatus.UPLOADED else MediaUploadStatus.FAILED)

            val processingStatus = runCatching {
                MediaProcessingStatus.valueOf((map["processingStatus"] as? String)?.uppercase() ?: MediaProcessingStatus.READY.name)
            }.getOrDefault(MediaProcessingStatus.READY)

            return when (mediaType) {
                MediaType.IMAGE -> Image(
                    id = id,
                    url = url,
                    thumbnailUrl = thumbnailUrl,
                    dimensions = resolvedDimensions,
                    mimeType = mimeType,
                    byteSizeBytes = byteSize,
                    altText = altText,
                    uploadStatus = uploadStatus,
                    processingStatus = processingStatus,
                    uploadProgress = if (uploadStatus == MediaUploadStatus.UPLOADED) 1f else 0f
                )
                MediaType.VIDEO -> {
                    val durationMs = (map["durationMs"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                    Video(
                        id = id,
                        url = url,
                        thumbnailUrl = thumbnailUrl,
                        dimensions = resolvedDimensions,
                        mimeType = mimeType,
                        byteSizeBytes = byteSize,
                        durationMs = durationMs,
                        altText = altText,
                        uploadStatus = uploadStatus,
                        processingStatus = processingStatus,
                        uploadProgress = if (uploadStatus == MediaUploadStatus.UPLOADED) 1f else 0f
                    )
                }
            }
        }
    }
}

fun VoidMedia.withStatus(
    uploadStatus: MediaUploadStatus = this.uploadStatus,
    processingStatus: MediaProcessingStatus = this.processingStatus,
    uploadProgress: Float = this.uploadProgress,
    url: String? = this.url,
    thumbnailUrl: String? = this.thumbnailUrl,
    errorMessage: String? = this.errorMessage
): VoidMedia {
    return when (this) {
        is VoidMedia.Image -> copy(
            uploadStatus = uploadStatus,
            processingStatus = processingStatus,
            uploadProgress = uploadProgress.coerceIn(0f, 1f),
            url = url,
            thumbnailUrl = thumbnailUrl,
            errorMessage = errorMessage
        )
        is VoidMedia.Video -> copy(
            uploadStatus = uploadStatus,
            processingStatus = processingStatus,
            uploadProgress = uploadProgress.coerceIn(0f, 1f),
            url = url,
            thumbnailUrl = thumbnailUrl,
            errorMessage = errorMessage
        )
    }
}
