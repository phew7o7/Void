package com.example.core.util

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.model.MediaDimensions
import com.example.domain.model.MediaProcessingStatus
import com.example.domain.model.MediaUploadStatus
import com.example.domain.model.VoidMedia
import java.util.UUID

interface MediaMetadataExtractor {
    fun buildLocalAttachment(uriString: String, preferVideo: Boolean = false): Result<VoidMedia>
}

class AndroidMediaMetadataExtractor(
    private val context: Context
) : MediaMetadataExtractor {

    override fun buildLocalAttachment(uriString: String, preferVideo: Boolean): Result<VoidMedia> {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid media selection."))

        val resolver = context.contentResolver
        val mimeType = runCatching { resolver.getType(uri) }.getOrNull()
        val isVideo = when {
            mimeType?.startsWith("video/", ignoreCase = true) == true -> true
            mimeType?.startsWith("image/", ignoreCase = true) == true -> false
            else -> preferVideo
        }

        val byteSize = readByteSize(uri)
        val id = "media_${UUID.randomUUID()}"

        return if (isVideo) {
            val videoMeta = extractVideoMetadata(uri)
            Result.success(
                VoidMedia.Video(
                    id = id,
                    localUriString = uriString,
                    dimensions = videoMeta.dimensions,
                    mimeType = mimeType ?: "video/mp4",
                    byteSizeBytes = byteSize,
                    durationMs = videoMeta.durationMs,
                    uploadStatus = MediaUploadStatus.LOCAL_PREVIEW,
                    processingStatus = MediaProcessingStatus.NONE
                )
            )
        } else {
            val dimensions = extractImageDimensions(uri)
            Result.success(
                VoidMedia.Image(
                    id = id,
                    localUriString = uriString,
                    dimensions = dimensions,
                    mimeType = mimeType ?: "image/jpeg",
                    byteSizeBytes = byteSize,
                    uploadStatus = MediaUploadStatus.LOCAL_PREVIEW,
                    processingStatus = MediaProcessingStatus.NONE
                )
            )
        }
    }

    private fun readByteSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx).coerceAtLeast(0L) else 0L
                } else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    private fun extractImageDimensions(uri: Uri): MediaDimensions {
        return runCatching {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
            if (options.outWidth > 0 && options.outHeight > 0) {
                MediaDimensions(width = options.outWidth, height = options.outHeight)
            } else {
                MediaDimensions()
            }
        }.getOrDefault(MediaDimensions())
    }

    private data class VideoMetadataResult(
        val dimensions: MediaDimensions = MediaDimensions(),
        val durationMs: Long = 0L
    )

    private fun extractVideoMetadata(uri: Uri): VideoMetadataResult {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val widthRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val heightRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val dimensions = if (widthRaw > 0 && heightRaw > 0) {
                if (rotation == 90 || rotation == 270) {
                    MediaDimensions(width = heightRaw, height = widthRaw)
                } else {
                    MediaDimensions(width = widthRaw, height = heightRaw)
                }
            } else {
                MediaDimensions()
            }
            VideoMetadataResult(dimensions = dimensions, durationMs = durationMs.coerceAtLeast(0L))
        } catch (_: Exception) {
            VideoMetadataResult()
        } finally {
            runCatching { retriever.release() }
        }
    }
}
