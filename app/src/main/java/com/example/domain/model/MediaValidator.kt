package com.example.domain.model

import java.util.Locale

object MediaValidator {
    const val MAX_ATTACHMENTS = 4
    const val MAX_IMAGE_BYTES = 10L * 1024L * 1024L // 10 MB
    const val MAX_VIDEO_BYTES = 50L * 1024L * 1024L // 50 MB
    const val MAX_VIDEO_DURATION_MS = 180_000L // 3 minutes
    const val MAX_ALT_TEXT_LENGTH = 200

    val ALLOWED_IMAGE_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/gif",
        "image/heic",
        "image/heif"
    )

    val ALLOWED_VIDEO_MIME_TYPES = setOf(
        "video/mp4",
        "video/webm",
        "video/quicktime",
        "video/3gpp"
    )

    fun isSafeRemoteUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val normalized = url.trim().lowercase(Locale.ROOT)
        return normalized.startsWith("https://")
    }

    fun validateLocalSelection(media: VoidMedia): Result<VoidMedia> {
        if (media.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Media identifier cannot be empty."))
        }
        val normalizedMime = media.mimeType?.trim()?.lowercase(Locale.ROOT)
        when (media) {
            is VoidMedia.Image -> {
                if (normalizedMime != null && normalizedMime !in ALLOWED_IMAGE_MIME_TYPES) {
                    return Result.failure(IllegalArgumentException("Unsupported image format ($normalizedMime)."))
                }
                if (media.byteSizeBytes > MAX_IMAGE_BYTES) {
                    return Result.failure(IllegalArgumentException("Image exceeds 10 MB size limit."))
                }
            }
            is VoidMedia.Video -> {
                if (normalizedMime != null && normalizedMime !in ALLOWED_VIDEO_MIME_TYPES) {
                    return Result.failure(IllegalArgumentException("Unsupported video format ($normalizedMime)."))
                }
                if (media.byteSizeBytes > MAX_VIDEO_BYTES) {
                    return Result.failure(IllegalArgumentException("Video exceeds 50 MB size limit."))
                }
                if (media.durationMs > MAX_VIDEO_DURATION_MS) {
                    return Result.failure(IllegalArgumentException("Video exceeds 3 minute duration limit."))
                }
            }
        }
        if ((media.altText?.length ?: 0) > MAX_ALT_TEXT_LENGTH) {
            return Result.failure(IllegalArgumentException("Alt text cannot exceed $MAX_ALT_TEXT_LENGTH characters."))
        }
        return Result.success(media)
    }

    fun validateAttachmentList(items: List<VoidMedia>): Result<List<VoidMedia>> {
        if (items.size > MAX_ATTACHMENTS) {
            return Result.failure(IllegalArgumentException("A post can include at most $MAX_ATTACHMENTS media attachments."))
        }
        if (items.map { it.id }.distinct().size != items.size) {
            return Result.failure(IllegalArgumentException("Duplicate media attachment identifiers detected."))
        }
        for (item in items) {
            val check = validateLocalSelection(item)
            if (check.isFailure) return Result.failure(check.exceptionOrNull()!!)
        }
        return Result.success(items)
    }

    /**
     * Ensures only uploaded HTTPS media references and validated metadata can be persisted to Firestore.
     * Prevents writing binary payloads or private local content:// / file:// URIs to Firestore.
     */
    fun validateForPostPersistence(items: List<VoidMedia>): Result<List<VoidMedia>> {
        val listValidation = validateAttachmentList(items)
        if (listValidation.isFailure) return listValidation

        for (item in items) {
            if (item.uploadStatus != MediaUploadStatus.UPLOADED || !isSafeRemoteUrl(item.url)) {
                return Result.failure(
                    IllegalStateException("All media attachments must finish cloud upload before publishing.")
                )
            }
            if (!item.thumbnailUrl.isNullOrBlank() && !isSafeRemoteUrl(item.thumbnailUrl)) {
                return Result.failure(IllegalArgumentException("Invalid remote thumbnail reference."))
            }
        }
        return Result.success(items)
    }
}
