package com.example.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.PostRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.PostRepository
import com.example.domain.model.AuthState
import com.example.domain.model.Post
import com.example.domain.model.StoryItem
import com.example.domain.model.UserStoryGroup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Collections

data class FeedUiState(
    val posts: List<Post> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val feedbackMessage: String? = null,
    val storyGroups: List<UserStoryGroup> = emptyList()
)

class FeedViewModel(
    private val postRepository: PostRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val inProgressLikes = Collections.synchronizedSet(mutableSetOf<String>())
    private var observeJob: Job? = null

    init {
        initializeStoryGroups()
        observePosts()
    }

    private fun initializeStoryGroups() {
        val currentUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        val currentUserId = currentUser?.uid ?: "current_user"
        val currentUserName = currentUser?.displayName?.ifBlank { "You" } ?: "You"

        val initialGroups = listOf(
            UserStoryGroup(
                authorId = currentUserId,
                authorDisplayName = currentUserName,
                isCurrentUser = true,
                stories = emptyList()
            ),
            UserStoryGroup(
                authorId = "system_echo",
                authorDisplayName = "Echo Void",
                isCurrentUser = false,
                stories = listOf(
                    StoryItem(
                        id = "story_1",
                        authorId = "system_echo",
                        authorDisplayName = "Echo Void",
                        text = "The horizon expands into darkness. Night Forest atmosphere is calm.",
                        createdAt = System.currentTimeMillis() - 1000 * 60 * 30,
                        isViewed = false
                    ),
                    StoryItem(
                        id = "story_2",
                        authorId = "system_echo",
                        authorDisplayName = "Echo Void",
                        text = "New signals detected across the digital territories of World.",
                        createdAt = System.currentTimeMillis() - 1000 * 60 * 15,
                        isViewed = false
                    )
                )
            ),
            UserStoryGroup(
                authorId = "system_nexus",
                authorDisplayName = "Nexus",
                isCurrentUser = false,
                stories = listOf(
                    StoryItem(
                        id = "story_3",
                        authorId = "system_nexus",
                        authorDisplayName = "Nexus",
                        text = "Welcome to VOID. Connect with peers, share moments, and explore.",
                        createdAt = System.currentTimeMillis() - 1000 * 60 * 60,
                        isViewed = false
                    )
                )
            ),
            UserStoryGroup(
                authorId = "system_solitude",
                authorDisplayName = "Solitude",
                isCurrentUser = false,
                stories = listOf(
                    StoryItem(
                        id = "story_4",
                        authorId = "system_solitude",
                        authorDisplayName = "Solitude",
                        text = "A quiet stream without noise. Stillness is a feature.",
                        createdAt = System.currentTimeMillis() - 1000 * 60 * 120,
                        isViewed = true
                    )
                )
            )
        )

        _uiState.value = _uiState.value.copy(storyGroups = initialGroups)
    }

    private fun observePosts(isRefresh: Boolean = false) {
        val currentUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        val currentUserId = currentUser?.uid

        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = !isRefresh && _uiState.value.posts.isEmpty(),
                isRefreshing = isRefresh,
                errorMessage = null
            )
            try {
                postRepository.getPosts(currentUserId).collect { result ->
                    result.onSuccess { posts ->
                        _uiState.value = _uiState.value.copy(
                            posts = posts,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null
                        )
                    }.onFailure { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = exception.message ?: "Failed to load posts."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = e.message ?: "Failed to observe feed."
                )
            }
        }
    }

    fun refresh() {
        observePosts(isRefresh = true)
    }

    fun markStoryAsViewed(storyItem: StoryItem) {
        val updatedGroups = _uiState.value.storyGroups.map { group ->
            if (group.authorId == storyItem.authorId) {
                val updatedStories = group.stories.map { story ->
                    if (story.id == storyItem.id) {
                        story.copy(isViewed = true)
                    } else {
                        story
                    }
                }
                group.copy(stories = updatedStories)
            } else {
                group
            }
        }
        _uiState.value = _uiState.value.copy(storyGroups = updatedGroups)
    }

    fun addUserStory(text: String, mediaUrl: String? = null) {
        val currentUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        val currentUserId = currentUser?.uid ?: "current_user"
        val currentUserName = currentUser?.displayName?.ifBlank { "You" } ?: "You"

        val newStory = StoryItem(
            id = "story_${System.currentTimeMillis()}",
            authorId = currentUserId,
            authorDisplayName = currentUserName,
            text = text,
            mediaUrl = mediaUrl,
            createdAt = System.currentTimeMillis(),
            isViewed = true
        )

        val updatedGroups = _uiState.value.storyGroups.map { group ->
            if (group.isCurrentUser) {
                group.copy(stories = group.stories + newStory)
            } else {
                group
            }
        }
        _uiState.value = _uiState.value.copy(storyGroups = updatedGroups)
    }

    fun deletePost(postId: String) {
        hidePostFromSession(postId)
    }

    fun hidePostFromSession(postId: String) {
        val filtered = _uiState.value.posts.filterNot { it.id == postId }
        _uiState.value = _uiState.value.copy(
            posts = filtered,
            feedbackMessage = "Hidden from this session. Refresh to restore."
        )
    }

    fun toggleLike(post: Post) {
        val currentUser = (authRepository.authState.value as? AuthState.Authenticated)?.user
        if (currentUser == null) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Sign in to echo posts.")
            return
        }

        if (!inProgressLikes.add(post.id)) {
            return
        }

        val previousIsLiked = post.isLiked
        val previousLikesCount = post.likesCount
        val targetIsLiked = !previousIsLiked
        val targetLikesCount = if (targetIsLiked) previousLikesCount + 1 else (previousLikesCount - 1).coerceAtLeast(0)

        // Optimistic UI update
        val updatedPosts = _uiState.value.posts.map {
            if (it.id == post.id) {
                it.copy(isLiked = targetIsLiked, likesCount = targetLikesCount)
            } else {
                it
            }
        }
        _uiState.value = _uiState.value.copy(posts = updatedPosts)

        viewModelScope.launch {
            try {
                val result = if (targetIsLiked) {
                    postRepository.likePost(post.id, currentUser.uid)
                } else {
                    postRepository.unlikePost(post.id, currentUser.uid)
                }

                result.onFailure { error ->
                    rollbackLike(post.id, previousIsLiked, previousLikesCount, error.message ?: "Failed to update like.")
                }
            } catch (e: CancellationException) {
                rollbackLike(post.id, previousIsLiked, previousLikesCount, null)
                throw e
            } catch (e: Exception) {
                rollbackLike(post.id, previousIsLiked, previousLikesCount, e.message ?: "Failed to update like.")
            } finally {
                inProgressLikes.remove(post.id)
            }
        }
    }

    private fun rollbackLike(
        postId: String,
        previousIsLiked: Boolean,
        previousLikesCount: Long,
        feedback: String?
    ) {
        val revertedPosts = _uiState.value.posts.map {
            if (it.id == postId) {
                it.copy(isLiked = previousIsLiked, likesCount = previousLikesCount)
            } else {
                it
            }
        }
        _uiState.value = _uiState.value.copy(
            posts = revertedPosts,
            feedbackMessage = feedback ?: _uiState.value.feedbackMessage
        )
    }

    fun showFeedback(message: String) {
        _uiState.value = _uiState.value.copy(feedbackMessage = message)
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

class FeedViewModelFactory(
    private val postRepository: PostRepository = PostRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FeedViewModel::class.java)) {
            return FeedViewModel(postRepository, authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
