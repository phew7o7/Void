package com.example.data.repository

import com.example.domain.model.VoidMedia
import kotlinx.coroutines.flow.Flow

sealed interface MediaUploadEvent {
    data class Progress(val mediaId: String, val fraction: Float) : MediaUploadEvent
    data class Completed(val media: VoidMedia) : MediaUploadEvent
    data class Failed(val mediaId: String, val reason: String) : MediaUploadEvent
    data class Canceled(val mediaId: String) : MediaUploadEvent
}

interface MediaUploadRepository {
    val isRemoteUploadAvailable: Boolean
    val statusNotice: String?

    fun uploadMedia(
        media: VoidMedia,
        ownerUid: String,
        draftId: String
    ): Flow<MediaUploadEvent>

    fun cancelUpload(mediaId: String)
}
