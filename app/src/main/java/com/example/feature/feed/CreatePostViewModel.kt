package com.example.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.ui.media.VoidPostDraftStore
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.MediaMetadataExtractor
import com.example.core.util.PostRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.MediaUploadEvent
import com.example.data.repository.MediaUploadRepository
import com.example.data.repository.PostRepository
import com.example.domain.model.AuthState
import com.example.domain.model.MediaUploadStatus
import com.example.domain.model.MediaValidator
import com.example.domain.model.PostValidator
import com.example.domain.model.VoidMedia
import com.example.domain.model.withStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CreatePostUiState(
    val draftId: String = VoidPostDraftStore.getOrCreateDraftId(),
    val caption: String = "",
    val attachments: List<VoidMedia> = emptyList(),
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val storageNotice: String? = null
) {
    val isUploadingAny: Boolean
        get() = attachments.any { it.uploadStatus == MediaUploadStatus.UPLOADING }

    val hasUnuploadedAttachments: Boolean
        get() = attachments.any { !it.isRemotePersisted }

    val hasFailedOrCanceledUploads: Boolean
        get() = attachments.any {
            it.uploadStatus == MediaUploadStatus.FAILED || it.uploadStatus == MediaUploadStatus.CANCELED
        }

    val canAddMoreMedia: Boolean
        get() = attachments.size < MediaValidator.MAX_ATTACHMENTS && !isLoading

    val canPublish: Boolean
        get() = !isLoading &&
            !isUploadingAny &&
            caption.isNotBlank() &&
            caption.length <= 500
}

class CreatePostViewModel(
    private val postRepository: PostRepository,
    private val authRepository: AuthRepository,
    private val mediaUploadRepository: MediaUploadRepository? = null,
    private val mediaMetadataExtractor: MediaMetadataExtractor? = null,
    private val draftStore: VoidPostDraftStore = VoidPostDraftStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState())
    val uiState: StateFlow<CreatePostUiState> = _uiState.asStateFlow()

    private val activeUploadJobs = mutableMapOf<String, Job>()

    private fun initialState(): CreatePostUiState {
        val existingDraft = draftStore.currentDraft()
        return if (existingDraft != null) {
            CreatePostUiState(
                draftId = existingDraft.draftId,
                caption = existingDraft.caption,
                attachments = existingDraft.attachments,
                storageNotice = mediaUploadRepository?.statusNotice
            )
        } else {
            CreatePostUiState(
                draftId = draftStore.getOrCreateDraftId(),
                storageNotice = mediaUploadRepository?.statusNotice
            )
        }
    }

    private fun persistDraft(state: CreatePostUiState) {
        if (!state.isSuccess) {
            draftStore.saveDraft(state.draftId, state.caption, state.attachments)
        }
    }

    fun updateCaption(caption: String) {
        val next = _uiState.value.copy(caption = caption, errorMessage = null)
        _uiState.value = next
        persistDraft(next)
    }

    fun addPickedUris(uriStrings: List<String>, preferVideo: Boolean = false) {
        if (uriStrings.isEmpty()) return
        val extractor = mediaMetadataExtractor
        if (extractor == null) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Media reader is unavailable on this screen."
            )
            return
        }

        val currentCount = _uiState.value.attachments.size
        val availableSlots = (MediaValidator.MAX_ATTACHMENTS - currentCount).coerceAtLeast(0)
        if (availableSlots == 0) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Maximum ${MediaValidator.MAX_ATTACHMENTS} media attachments per post."
            )
            return
        }

        val accepted = uriStrings.take(availableSlots)
        val skippedCount = (uriStrings.size - accepted.size).coerceAtLeast(0)

        for (uriString in accepted) {
            val extracted = extractor.buildLocalAttachment(uriString, preferVideo = preferVideo)
            extracted.onSuccess { media ->
                addAttachment(media, autoUpload = true)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    errorMessage = err.message ?: "Unable to read selected media."
                )
            }
        }

        if (skippedCount > 0) {
            _uiState.value = _uiState.value.copy(
                statusMessage = "$skippedCount extra item(s) skipped (max ${MediaValidator.MAX_ATTACHMENTS} attachments)."
            )
        }
    }

    fun addAttachment(media: VoidMedia, autoUpload: Boolean = true) {
        val current = _uiState.value
        if (current.attachments.size >= MediaValidator.MAX_ATTACHMENTS) {
            _uiState.value = current.copy(
                errorMessage = "A post can include at most ${MediaValidator.MAX_ATTACHMENTS} media attachments."
            )
            return
        }

        if (current.attachments.any {
                it.id == media.id ||
                    (!media.localUriString.isNullOrBlank() && it.localUriString == media.localUriString)
            }
        ) {
            _uiState.value = current.copy(statusMessage = "That media item is already attached.")
            return
        }

        val validation = MediaValidator.validateLocalSelection(media)
        if (validation.isFailure) {
            _uiState.value = current.copy(
                errorMessage = validation.exceptionOrNull()?.message ?: "Invalid media attachment."
            )
            return
        }

        val nextState = current.copy(
            attachments = current.attachments + media,
            errorMessage = null
        )
        _uiState.value = nextState
        persistDraft(nextState)

        if (autoUpload && !media.isRemotePersisted && mediaUploadRepository != null) {
            uploadAttachment(media.id)
        }
    }

    fun removeAttachment(mediaId: String) {
        cancelUploadInternal(mediaId, markCanceled = false)
        val current = _uiState.value
        val updated = current.attachments.filterNot { it.id == mediaId }
        val next = current.copy(attachments = updated, errorMessage = null)
        _uiState.value = next
        persistDraft(next)
    }

    fun moveAttachment(fromIndex: Int, toIndex: Int) {
        val current = _uiState.value
        val list = current.attachments.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        val next = current.copy(attachments = list)
        _uiState.value = next
        persistDraft(next)
    }

    fun uploadAttachment(mediaId: String) {
        val current = _uiState.value
        val target = current.attachments.find { it.id == mediaId } ?: return
        if (target.isRemotePersisted) return
        if (activeUploadJobs[mediaId]?.isActive == true) return

        val authState = authRepository.authState.value
        val user = (authState as? AuthState.Authenticated)?.user
        if (user == null) {
            updateAttachmentState(mediaId) {
                it.withStatus(
                    uploadStatus = MediaUploadStatus.FAILED,
                    uploadProgress = 0f,
                    errorMessage = "Sign in to upload media."
                )
            }
            return
        }

        val repo = mediaUploadRepository
        if (repo == null) {
            updateAttachmentState(mediaId) {
                it.withStatus(
                    uploadStatus = MediaUploadStatus.FAILED,
                    uploadProgress = 0f,
                    errorMessage = "Cloud storage upload service is unavailable."
                )
            }
            return
        }

        updateAttachmentState(mediaId) {
            it.withStatus(
                uploadStatus = MediaUploadStatus.UPLOADING,
                uploadProgress = 0.02f,
                errorMessage = null
            )
        }

        val job = viewModelScope.launch {
            try {
                repo.uploadMedia(
                    media = target,
                    ownerUid = user.uid,
                    draftId = _uiState.value.draftId
                ).collect { event ->
                    when (event) {
                        is MediaUploadEvent.Progress -> {
                            updateAttachmentState(mediaId) {
                                it.withStatus(
                                    uploadStatus = MediaUploadStatus.UPLOADING,
                                    uploadProgress = event.fraction.coerceIn(0f, 0.99f),
                                    errorMessage = null
                                )
                            }
                        }

                        is MediaUploadEvent.Completed -> {
                            updateAttachmentState(mediaId) { event.media }
                        }

                        is MediaUploadEvent.Failed -> {
                            updateAttachmentState(mediaId) {
                                it.withStatus(
                                    uploadStatus = MediaUploadStatus.FAILED,
                                    uploadProgress = 0f,
                                    errorMessage = event.reason
                                )
                            }
                            _uiState.value = _uiState.value.copy(errorMessage = event.reason)
                        }

                        is MediaUploadEvent.Canceled -> {
                            updateAttachmentState(mediaId) {
                                it.withStatus(
                                    uploadStatus = MediaUploadStatus.CANCELED,
                                    uploadProgress = 0f,
                                    errorMessage = "Upload canceled."
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                updateAttachmentState(mediaId) {
                    if (it.uploadStatus == MediaUploadStatus.UPLOADING) {
                        it.withStatus(
                            uploadStatus = MediaUploadStatus.CANCELED,
                            uploadProgress = 0f,
                            errorMessage = "Upload canceled."
                        )
                    } else {
                        it
                    }
                }
                throw e
            } finally {
                activeUploadJobs.remove(mediaId)
            }
        }
        activeUploadJobs[mediaId] = job
    }

    fun retryUpload(mediaId: String) {
        val item = _uiState.value.attachments.find { it.id == mediaId } ?: return
        if (item.isRemotePersisted || item.uploadStatus == MediaUploadStatus.UPLOADING) return
        _uiState.value = _uiState.value.copy(errorMessage = null)
        uploadAttachment(mediaId)
    }

    fun cancelUpload(mediaId: String) {
        cancelUploadInternal(mediaId, markCanceled = true)
    }

    private fun cancelUploadInternal(mediaId: String, markCanceled: Boolean) {
        mediaUploadRepository?.cancelUpload(mediaId)
        activeUploadJobs.remove(mediaId)?.cancel()
        if (markCanceled) {
            updateAttachmentState(mediaId) {
                it.withStatus(
                    uploadStatus = MediaUploadStatus.CANCELED,
                    uploadProgress = 0f,
                    errorMessage = "Upload canceled."
                )
            }
        }
    }

    fun submitPost() {
        val snapshot = _uiState.value
        if (snapshot.isLoading) return

        val authState = authRepository.authState.value
        val user = (authState as? AuthState.Authenticated)?.user
        if (user == null) {
            _uiState.value = snapshot.copy(errorMessage = "You must be signed in to post.")
            return
        }

        val validationResult = PostValidator.validateContent(snapshot.caption)
        if (validationResult.isFailure) {
            _uiState.value = snapshot.copy(
                errorMessage = validationResult.exceptionOrNull()?.message ?: "Invalid post content."
            )
            return
        }
        val validContent = validationResult.getOrThrow()

        if (snapshot.isUploadingAny) {
            _uiState.value = snapshot.copy(
                errorMessage = "Wait for media uploads to complete or cancel them before publishing."
            )
            return
        }

        _uiState.value = snapshot.copy(isLoading = true, errorMessage = null)

        viewModelScope.launch {

            // Ensure every attached media item has been remotely uploaded before Firestore persistence
            var currentAttachments = _uiState.value.attachments
            if (currentAttachments.any { !it.isRemotePersisted }) {
                val repo = mediaUploadRepository
                if (repo == null || !repo.isRemoteUploadAvailable) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Media uploads require Firebase Storage access. Remove local attachments to publish text-only, or configure Storage."
                    )
                    return@launch
                }

                for (item in currentAttachments) {
                    if (item.isRemotePersisted) continue
                    val uploadSucceeded = uploadAttachmentSynchronously(
                        media = item,
                        ownerUid = user.uid,
                        draftId = _uiState.value.draftId,
                        repo = repo
                    )
                    if (!uploadSucceeded) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = _uiState.value.errorMessage
                                ?: "One or more media uploads failed. Retry or remove failed attachments before publishing."
                        )
                        return@launch
                    }
                }
                currentAttachments = _uiState.value.attachments
            }

            val persistenceCheck = MediaValidator.validateForPostPersistence(currentAttachments)
            if (persistenceCheck.isFailure) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = persistenceCheck.exceptionOrNull()?.message
                        ?: "Media attachments are not ready for publishing."
                )
                return@launch
            }

            val result = postRepository.createPost(
                authorId = user.uid,
                authorDisplayName = user.displayName,
                content = validContent,
                mediaAttachments = currentAttachments
            )

            result.onSuccess {
                draftStore.clear()
                _uiState.value = CreatePostUiState(
                    draftId = draftStore.getOrCreateDraftId(),
                    caption = "",
                    attachments = emptyList(),
                    isLoading = false,
                    isSuccess = true,
                    storageNotice = mediaUploadRepository?.statusNotice
                )
            }.onFailure { exception ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = exception.message ?: "Failed to create post."
                )
            }
        }
    }

    private suspend fun uploadAttachmentSynchronously(
        media: VoidMedia,
        ownerUid: String,
        draftId: String,
        repo: MediaUploadRepository
    ): Boolean {
        var succeeded = false
        updateAttachmentState(media.id) {
            it.withStatus(
                uploadStatus = MediaUploadStatus.UPLOADING,
                uploadProgress = 0.02f,
                errorMessage = null
            )
        }
        repo.uploadMedia(media, ownerUid, draftId).collect { event ->
            when (event) {
                is MediaUploadEvent.Progress -> {
                    updateAttachmentState(media.id) {
                        it.withStatus(
                            uploadStatus = MediaUploadStatus.UPLOADING,
                            uploadProgress = event.fraction.coerceIn(0f, 0.99f)
                        )
                    }
                }
                is MediaUploadEvent.Completed -> {
                    succeeded = true
                    updateAttachmentState(media.id) { event.media }
                }
                is MediaUploadEvent.Failed -> {
                    updateAttachmentState(media.id) {
                        it.withStatus(
                            uploadStatus = MediaUploadStatus.FAILED,
                            uploadProgress = 0f,
                            errorMessage = event.reason
                        )
                    }
                    _uiState.value = _uiState.value.copy(errorMessage = event.reason)
                }
                is MediaUploadEvent.Canceled -> {
                    updateAttachmentState(media.id) {
                        it.withStatus(
                            uploadStatus = MediaUploadStatus.CANCELED,
                            uploadProgress = 0f,
                            errorMessage = "Upload canceled."
                        )
                    }
                }
            }
        }
        return succeeded
    }

    fun createPost(content: String) {
        updateCaption(content)
        submitPost()
    }

    fun clearDraft() {
        activeUploadJobs.keys.toList().forEach { id ->
            cancelUploadInternal(id, markCanceled = false)
        }
        draftStore.clear()
        _uiState.value = CreatePostUiState(
            draftId = draftStore.getOrCreateDraftId(),
            storageNotice = mediaUploadRepository?.statusNotice
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    private fun updateAttachmentState(mediaId: String, transform: (VoidMedia) -> VoidMedia) {
        val current = _uiState.value
        val updatedList = current.attachments.map { item ->
            if (item.id == mediaId) transform(item) else item
        }
        val next = current.copy(attachments = updatedList)
        _uiState.value = next
        persistDraft(next)
    }

    override fun onCleared() {
        activeUploadJobs.keys.toList().forEach { mediaId ->
            mediaUploadRepository?.cancelUpload(mediaId)
            activeUploadJobs.remove(mediaId)?.cancel()
        }
        super.onCleared()
    }
}

class CreatePostViewModelFactory(
    private val postRepository: PostRepository = PostRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance,
    private val mediaUploadRepository: MediaUploadRepository? = null,
    private val mediaMetadataExtractor: MediaMetadataExtractor? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CreatePostViewModel::class.java)) {
            return CreatePostViewModel(
                postRepository = postRepository,
                authRepository = authRepository,
                mediaUploadRepository = mediaUploadRepository,
                mediaMetadataExtractor = mediaMetadataExtractor
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
