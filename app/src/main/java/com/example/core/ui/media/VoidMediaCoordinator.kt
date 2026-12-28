package com.example.core.ui.media

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.model.VoidMedia
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Coordinates inline video playback so only one post video plays at a time
 * and playback pauses/releases cleanly when focus shifts or a screen exits.
 */
class VoidVideoPlaybackCoordinator {
    private val _activeVideoKey = MutableStateFlow<String?>(null)
    val activeVideoKey: StateFlow<String?> = _activeVideoKey.asStateFlow()

    fun requestPlayback(videoKey: String) {
        _activeVideoKey.value = videoKey
    }

    fun release(videoKey: String) {
        if (_activeVideoKey.value == videoKey) {
            _activeVideoKey.value = null
        }
    }

    fun releaseAll() {
        _activeVideoKey.value = null
    }
}

val LocalVoidVideoCoordinator = staticCompositionLocalOf { VoidVideoPlaybackCoordinator() }

/**
 * In-memory session-only draft store for Create Post.
 * Preserves caption and attachments across temporary navigation within the current session.
 * Does NOT persist across process kills or app restarts.
 */
data class CreatePostDraft(
    val draftId: String,
    val caption: String = "",
    val attachments: List<VoidMedia> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

object VoidPostDraftStore {
    private val _draft = MutableStateFlow<CreatePostDraft?>(null)
    val draft: StateFlow<CreatePostDraft?> = _draft.asStateFlow()

    fun getOrCreateDraftId(): String {
        return _draft.value?.draftId ?: "draft_${System.currentTimeMillis()}"
    }

    fun saveDraft(draftId: String, caption: String, attachments: List<VoidMedia>) {
        if (caption.isBlank() && attachments.isEmpty()) {
            _draft.value = null
        } else {
            _draft.value = CreatePostDraft(
                draftId = draftId,
                caption = caption,
                attachments = attachments,
                updatedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun currentDraft(): CreatePostDraft? = _draft.value

    fun clear() {
        _draft.value = null
    }
}
