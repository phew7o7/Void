package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.domain.model.MediaProcessingStatus
import com.example.domain.model.MediaUploadStatus
import com.example.domain.model.MediaValidator
import com.example.domain.model.VoidMedia
import com.example.domain.model.withStatus
import com.google.firebase.FirebaseApp
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.UploadTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.concurrent.ConcurrentHashMap

class FirebaseMediaUploadRepository(
    private val context: Context?,
    private val storageProvider: () -> FirebaseStorage? = {
        runCatching {
            val apps = FirebaseApp.getApps(context ?: return@runCatching null)
            if (apps.isEmpty()) null else FirebaseStorage.getInstance()
        }.getOrNull()
    }
) : MediaUploadRepository {

    companion object {
        private const val TAG = "FirebaseMediaUploadRepo"
        private const val UPLOAD_TIMEOUT_MS = 30_000L
    }

    private val activeTasks = ConcurrentHashMap<String, UploadTask>()

    override val isRemoteUploadAvailable: Boolean
        get() {
            val bucket = runCatching {
                FirebaseApp.getInstance().options.storageBucket
            }.getOrNull()
            return !bucket.isNullOrBlank() && storageProvider() != null
        }

    override val statusNotice: String
        get() = "Media attachments require Firebase Storage permissions on this project. Local previews cannot be stored in Firestore."

    override fun uploadMedia(
        media: VoidMedia,
        ownerUid: String,
        draftId: String
    ): Flow<MediaUploadEvent> = callbackFlow {
        if (ownerUid.isBlank()) {
            trySend(MediaUploadEvent.Failed(media.id, "Sign in before uploading media."))
            close()
            return@callbackFlow
        }

        val validation = MediaValidator.validateLocalSelection(media)
        if (validation.isFailure) {
            trySend(
                MediaUploadEvent.Failed(
                    media.id,
                    validation.exceptionOrNull()?.message ?: "Invalid media attachment."
                )
            )
            close()
            return@callbackFlow
        }

        val localUriString = media.localUriString
        if (localUriString.isNullOrBlank()) {
            if (media.isRemotePersisted) {
                trySend(MediaUploadEvent.Completed(media))
            } else {
                trySend(MediaUploadEvent.Failed(media.id, "No local media source available for upload."))
            }
            close()
            return@callbackFlow
        }

        val storage = storageProvider()
        if (storage == null || !isRemoteUploadAvailable) {
            trySend(
                MediaUploadEvent.Failed(
                    media.id,
                    "Cloud storage is not configured in this environment. Remove attachment or retry later."
                )
            )
            close()
            return@callbackFlow
        }

        val uri = runCatching { Uri.parse(localUriString) }.getOrNull()
        val appContext = context
        if (uri == null || appContext == null) {
            trySend(MediaUploadEvent.Failed(media.id, "Unable to read selected media item."))
            close()
            return@callbackFlow
        }

        val safeExtension = when (media) {
            is VoidMedia.Image -> extensionFromMime(media.mimeType, defaultExt = "jpg")
            is VoidMedia.Video -> extensionFromMime(media.mimeType, defaultExt = "mp4")
        }
        val objectRef = storage.reference
            .child("posts")
            .child(ownerUid)
            .child(draftId.ifBlank { "draft" })
            .child("${media.id}.$safeExtension")

        val metadata = StorageMetadata.Builder()
            .setContentType(media.mimeType ?: if (media is VoidMedia.Video) "video/mp4" else "image/jpeg")
            .setCustomMetadata("ownerUid", ownerUid)
            .setCustomMetadata("mediaType", media.type.name)
            .build()

        var uploadTask: UploadTask? = null
        try {
            trySend(MediaUploadEvent.Progress(media.id, 0.02f))
            withTimeout(UPLOAD_TIMEOUT_MS) {
                val inputStream = appContext.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Selected media could not be opened.")
                inputStream.use { stream ->
                    val task = objectRef.putStream(stream, metadata)
                    uploadTask = task
                    activeTasks[media.id] = task
                    task.addOnProgressListener { snap ->
                        val total = snap.totalByteCount
                        if (total > 0L) {
                            val fraction = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.02f, 0.98f)
                            trySend(MediaUploadEvent.Progress(media.id, fraction))
                        }
                    }
                    task.await()
                }
                val downloadUri = objectRef.downloadUrl.await().toString()
                if (!MediaValidator.isSafeRemoteUrl(downloadUri)) {
                    throw IllegalStateException("Storage returned an invalid download URL.")
                }
                val completedMedia = media.withStatus(
                    uploadStatus = MediaUploadStatus.UPLOADED,
                    processingStatus = MediaProcessingStatus.READY,
                    uploadProgress = 1f,
                    url = downloadUri,
                    errorMessage = null
                )
                trySend(MediaUploadEvent.Completed(completedMedia))
            }
        } catch (e: CancellationException) {
            uploadTask?.cancel()
            trySend(MediaUploadEvent.Canceled(media.id))
            throw e
        } catch (e: StorageException) {
            Log.w(TAG, "Firebase Storage upload failed for ${media.id}: code=${e.errorCode}")
            val reason = when (e.errorCode) {
                StorageException.ERROR_NOT_AUTHENTICATED,
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Cloud storage access denied. Remote media storage rules may not be enabled for this project."
                StorageException.ERROR_CANCELED -> {
                    trySend(MediaUploadEvent.Canceled(media.id))
                    null
                }
                StorageException.ERROR_RETRY_LIMIT_EXCEEDED ->
                    "Upload timed out. Check connection and retry."
                else -> "Upload failed (code ${e.errorCode}). Retry or remove attachment."
            }
            if (reason != null) {
                trySend(MediaUploadEvent.Failed(media.id, reason))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Media upload failed for ${media.id}: ${e::class.simpleName}")
            trySend(
                MediaUploadEvent.Failed(
                    media.id,
                    e.message ?: "Media upload failed. Retry or remove attachment."
                )
            )
        } finally {
            activeTasks.remove(media.id)
        }

        close()
        awaitClose {
            activeTasks.remove(media.id)?.cancel()
        }
    }.flowOn(Dispatchers.IO)

    override fun cancelUpload(mediaId: String) {
        activeTasks.remove(mediaId)?.cancel()
    }

    private fun extensionFromMime(mimeType: String?, defaultExt: String): String {
        val sub = mimeType?.substringAfter('/', "")?.lowercase()?.takeIf { it.matches(Regex("[a-z0-9]{2,5}")) }
        return when (sub) {
            "jpeg" -> "jpg"
            "quicktime" -> "mov"
            null -> defaultExt
            else -> sub
        }
    }
}
