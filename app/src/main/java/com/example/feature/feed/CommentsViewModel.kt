package com.example.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.PostRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.PostRepository
import com.example.domain.model.AuthState
import com.example.domain.model.Comment
import com.example.domain.model.CommentValidator
import com.example.domain.model.Post
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.CommunityRepository
import com.example.feature.community.repository.LocalCommunityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CommentsUiState(
    val post: Post? = null,
    val isPostLoading: Boolean = true,
    val postErrorMessage: String? = null,
    val communityContext: Community? = null,
    val isPrivateRestricted: Boolean = false,
    val comments: List<Comment> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val isLikeInFlight: Boolean = false,
    val submitError: String? = null,
    val replyingTo: Comment? = null,
    val inputText: String = "",
    val highlightedCommentId: String? = null,
    val commentPageLimit: Int = 50,
    val hasMoreComments: Boolean = false,
    val feedbackMessage: String? = null
)

class CommentsViewModel(
    private val postId: String,
    private val postRepository: PostRepository,
    private val authRepository: AuthRepository,
    private val communityId: String? = null,
    private val highlightCommentId: String? = null,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance,
    initialPost: Post? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CommentsUiState(
            post = initialPost,
            isPostLoading = initialPost == null,
            highlightedCommentId = highlightCommentId
        )
    )
    val uiState: StateFlow<CommentsUiState> = _uiState.asStateFlow()

    private var observePostJob: Job? = null
    private var observeCommentsJob: Job? = null

    init {
        if (!communityId.isNullOrBlank()) {
            observeCommunityContextAndPost(communityId)
        } else {
            loadInitialPublicPost()
            observePublicPost()
        }
        observeComments(limit = _uiState.value.commentPageLimit)
    }

    private fun currentUserId(): String? {
        return (authRepository.authState.value as? AuthState.Authenticated)?.user?.uid
    }

    private fun observeCommunityContextAndPost(commId: String) {
        observePostJob?.cancel()
        observePostJob = viewModelScope.launch {
            try {
                launch {
                    communityRepository.getCommunity(commId).collect { community ->
                        val restricted = community != null &&
                            community.type == CommunityType.PRIVATE_GROUP &&
                            !community.isMember
                        _uiState.value = _uiState.value.copy(
                            communityContext = community,
                            isPrivateRestricted = restricted,
                            post = if (restricted) null else _uiState.value.post,
                            comments = if (restricted) emptyList() else _uiState.value.comments,
                            replyingTo = if (restricted) null else _uiState.value.replyingTo,
                            isPostLoading = if (community == null || restricted) false else _uiState.value.isPostLoading
                        )
                    }
                }
                launch {
                    communityRepository.observeCommunityPost(commId, postId).collect { commPost ->
                        val restricted = _uiState.value.isPrivateRestricted
                        _uiState.value = _uiState.value.copy(
                            post = if (restricted) null else commPost,
                            isPostLoading = false,
                            postErrorMessage = null
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isPostLoading = false,
                    postErrorMessage = e.message ?: "Failed to load community post."
                )
            }
        }
    }

    private fun loadInitialPublicPost() {
        viewModelScope.launch {
            try {
                val result = postRepository.getPostById(postId, currentUserId())
                result.onSuccess { fetched ->
                    if (fetched != null) {
                        _uiState.value = _uiState.value.copy(
                            post = fetched,
                            isPostLoading = false,
                            postErrorMessage = null
                        )
                    } else if (_uiState.value.post == null) {
                        _uiState.value = _uiState.value.copy(
                            isPostLoading = false,
                            postErrorMessage = null
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isPostLoading = false)
                    }
                }.onFailure { err ->
                    if (_uiState.value.post == null) {
                        _uiState.value = _uiState.value.copy(
                            isPostLoading = false,
                            postErrorMessage = err.message ?: "Failed to load post."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_uiState.value.post == null) {
                    _uiState.value = _uiState.value.copy(
                        isPostLoading = false,
                        postErrorMessage = e.message ?: "Failed to load post."
                    )
                }
            }
        }
    }

    private fun observePublicPost() {
        observePostJob?.cancel()
        observePostJob = viewModelScope.launch {
            try {
                postRepository.observePost(postId, currentUserId()).collect { result ->
                    result.onSuccess { livePost ->
                        if (livePost != null) {
                            _uiState.value = _uiState.value.copy(
                                post = livePost,
                                isPostLoading = false,
                                postErrorMessage = null
                            )
                        } else {
                            // Keep post = null when confirmed removed / missing in backend
                            _uiState.value = _uiState.value.copy(
                                isPostLoading = false
                            )
                        }
                    }.onFailure { err ->
                        if (_uiState.value.post == null) {
                            _uiState.value = _uiState.value.copy(
                                isPostLoading = false,
                                postErrorMessage = err.message ?: "Unable to observe post."
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_uiState.value.post == null) {
                    _uiState.value = _uiState.value.copy(
                        isPostLoading = false,
                        postErrorMessage = e.message ?: "Unable to load post."
                    )
                }
            }
        }
    }

    private fun observeComments(limit: Int, isRefresh: Boolean = false) {
        observeCommentsJob?.cancel()
        observeCommentsJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = !isRefresh && _uiState.value.comments.isEmpty(),
                isRefreshing = isRefresh,
                errorMessage = null
            )
            try {
                val flow = if (!communityId.isNullOrBlank()) {
                    communityRepository.getCommunityPostComments(communityId, postId)
                } else {
                    postRepository.getComments(postId, limit)
                }
                flow.collect { result ->
                    result.onSuccess { commentList ->
                        val deduped = commentList.distinctBy { it.id }
                        val activeReply = _uiState.value.replyingTo?.let { replyTarget ->
                            if (deduped.any { it.id == replyTarget.id }) replyTarget else null
                        }
                        _uiState.value = _uiState.value.copy(
                            comments = deduped,
                            replyingTo = activeReply,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null,
                            hasMoreComments = communityId.isNullOrBlank() && deduped.size >= limit
                        )
                    }.onFailure { exception ->
                        val isRestricted = exception is SecurityException
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isPrivateRestricted = isRestricted || _uiState.value.isPrivateRestricted,
                            comments = if (isRestricted) emptyList() else _uiState.value.comments,
                            post = if (isRestricted) null else _uiState.value.post,
                            replyingTo = if (isRestricted) null else _uiState.value.replyingTo,
                            errorMessage = exception.message ?: "Failed to load comments."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = e.message ?: "Failed to observe comments."
                )
            }
        }
    }

    fun refreshThread() {
        val currentLimit = _uiState.value.commentPageLimit
        if (!communityId.isNullOrBlank()) {
            observeCommunityContextAndPost(communityId)
            observeComments(limit = currentLimit, isRefresh = true)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, errorMessage = null)
            try {
                loadInitialPublicPost()
                val refreshResult = postRepository.refreshComments(postId, currentLimit)
                refreshResult.onSuccess { refreshed ->
                    val deduped = refreshed.distinctBy { it.id }
                    if (deduped.isNotEmpty() || _uiState.value.comments.isEmpty()) {
                        val activeReply = _uiState.value.replyingTo?.let { replyTarget ->
                            if (deduped.any { it.id == replyTarget.id }) replyTarget else null
                        }
                        _uiState.value = _uiState.value.copy(
                            comments = deduped,
                            replyingTo = activeReply,
                            isRefreshing = false,
                            errorMessage = null,
                            hasMoreComments = deduped.size >= currentLimit
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isRefreshing = false)
                    }
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isRefreshing = false,
                        errorMessage = err.message ?: "Failed to refresh comments."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isRefreshing = false,
                    errorMessage = e.message ?: "Refresh failed."
                )
            }
        }
    }

    fun loadMoreComments() {
        val state = _uiState.value
        if (state.isLoading || state.isRefreshing || !state.hasMoreComments || state.commentPageLimit >= 200) {
            return
        }
        val nextLimit = (state.commentPageLimit + 50).coerceAtMost(200)
        _uiState.value = state.copy(commentPageLimit = nextLimit)
        observeComments(limit = nextLimit, isRefresh = true)
    }

    fun retryAll() {
        if (!communityId.isNullOrBlank()) {
            observeCommunityContextAndPost(communityId)
        } else {
            loadInitialPublicPost()
            observePublicPost()
        }
        observeComments(limit = _uiState.value.commentPageLimit, isRefresh = false)
    }

    fun toggleLikePost() {
        val currentPost = _uiState.value.post ?: return
        if (_uiState.value.isLikeInFlight) return

        val currentUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        if (currentUser == null) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Sign in to echo posts.")
            return
        }

        if (!communityId.isNullOrBlank()) {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(isLikeInFlight = true)
                try {
                    val res = communityRepository.toggleLikeCommunityPost(
                        communityId = communityId,
                        postId = currentPost.id,
                        userId = currentUser.uid
                    )
                    res.onFailure { err ->
                        _uiState.value = _uiState.value.copy(
                            feedbackMessage = err.message ?: "Unable to update community reaction."
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.value = _uiState.value.copy(
                        feedbackMessage = e.message ?: "Unable to update reaction."
                    )
                } finally {
                    _uiState.value = _uiState.value.copy(isLikeInFlight = false)
                }
            }
            return
        }

        val previousIsLiked = currentPost.isLiked
        val previousCount = currentPost.likesCount
        val targetIsLiked = !previousIsLiked
        val targetCount = if (targetIsLiked) previousCount + 1 else (previousCount - 1).coerceAtLeast(0L)

        _uiState.value = _uiState.value.copy(
            post = currentPost.copy(isLiked = targetIsLiked, likesCount = targetCount),
            isLikeInFlight = true
        )

        viewModelScope.launch {
            try {
                val result = if (targetIsLiked) {
                    postRepository.likePost(currentPost.id, currentUser.uid)
                } else {
                    postRepository.unlikePost(currentPost.id, currentUser.uid)
                }

                result.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        post = _uiState.value.post?.copy(
                            isLiked = previousIsLiked,
                            likesCount = previousCount
                        ),
                        feedbackMessage = err.message ?: "Failed to update like."
                    )
                }
            } catch (e: CancellationException) {
                _uiState.value = _uiState.value.copy(
                    post = _uiState.value.post?.copy(
                        isLiked = previousIsLiked,
                        likesCount = previousCount
                    )
                )
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    post = _uiState.value.post?.copy(
                        isLiked = previousIsLiked,
                        likesCount = previousCount
                    ),
                    feedbackMessage = e.message ?: "Failed to update like."
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLikeInFlight = false)
            }
        }
    }

    fun onInputTextChanged(text: String) {
        _uiState.value = _uiState.value.copy(inputText = text, submitError = null)
    }

    fun onReplyToComment(comment: Comment) {
        // Honest 1-level reply nesting limit
        if (comment.parentCommentId == null) {
            _uiState.value = _uiState.value.copy(replyingTo = comment, submitError = null)
        } else {
            _uiState.value = _uiState.value.copy(
                feedbackMessage = "Nested replies are limited to 1 level."
            )
        }
    }

    fun onCancelReply() {
        _uiState.value = _uiState.value.copy(replyingTo = null)
    }

    fun submitComment() {
        if (_uiState.value.isSubmitting) {
            return
        }

        val currentUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        if (currentUser == null) {
            _uiState.value = _uiState.value.copy(submitError = "You must be signed in to comment.")
            return
        }

        if (_uiState.value.isPrivateRestricted) {
            _uiState.value = _uiState.value.copy(
                submitError = "Join this private enclave to participate in the thread."
            )
            return
        }

        val text = _uiState.value.inputText
        val validationResult = CommentValidator.validateContent(text)
        if (validationResult.isFailure) {
            _uiState.value = _uiState.value.copy(
                submitError = validationResult.exceptionOrNull()?.message ?: "Invalid comment."
            )
            return
        }

        val validContent = validationResult.getOrThrow()
        val parentId = _uiState.value.replyingTo?.id
        val previousCommentCount = _uiState.value.post?.commentCount ?: 0L

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSubmitting = true, submitError = null)
            try {
                val result = if (!communityId.isNullOrBlank()) {
                    communityRepository.createCommunityPostComment(
                        communityId = communityId,
                        postId = postId,
                        authorId = currentUser.uid,
                        authorDisplayName = currentUser.displayName,
                        content = validContent,
                        parentCommentId = parentId
                    )
                } else {
                    postRepository.createComment(
                        postId = postId,
                        authorId = currentUser.uid,
                        authorDisplayName = currentUser.displayName,
                        content = validContent,
                        parentCommentId = parentId
                    )
                }

                result.onSuccess { created ->
                    val updatedComments = (_uiState.value.comments + created).distinctBy { it.id }
                    val updatedPost = _uiState.value.post?.let { current ->
                        if (!communityId.isNullOrBlank()) current
                        else current.copy(commentCount = maxOf(current.commentCount, previousCommentCount + 1))
                    }
                    _uiState.value = _uiState.value.copy(
                        post = updatedPost,
                        comments = updatedComments,
                        isSubmitting = false,
                        inputText = "",
                        replyingTo = null,
                        submitError = null,
                        feedbackMessage = if (parentId != null) "Reply shared." else "Reflection shared."
                    )
                }.onFailure { exception ->
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        submitError = exception.message ?: "Failed to post comment."
                    )
                }
            } catch (e: CancellationException) {
                _uiState.value = _uiState.value.copy(isSubmitting = false)
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    submitError = e.message ?: "Failed to post comment."
                )
            }
        }
    }

    fun dismissHighlight() {
        _uiState.value = _uiState.value.copy(highlightedCommentId = null)
    }

    fun showFeedback(message: String) {
        _uiState.value = _uiState.value.copy(feedbackMessage = message)
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            submitError = null,
            postErrorMessage = null
        )
    }
}

class CommentsViewModelFactory(
    private val postId: String,
    private val postRepository: PostRepository = PostRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance,
    private val communityId: String? = null,
    private val highlightCommentId: String? = null,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance,
    private val initialPost: Post? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CommentsViewModel::class.java)) {
            return CommentsViewModel(
                postId = postId,
                postRepository = postRepository,
                authRepository = authRepository,
                communityId = communityId,
                highlightCommentId = highlightCommentId,
                communityRepository = communityRepository,
                initialPost = initialPost
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
