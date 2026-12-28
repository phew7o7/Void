package com.example.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.SocialRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.SocialRepository
import com.example.domain.model.AuthState
import com.example.domain.model.PublicProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class RelationshipType {
    FOLLOWERS,
    FOLLOWING
}

data class RelationshipListUiState(
    val users: List<PublicProfile> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null,
    val actionLoadingUids: Set<String> = emptySet()
)

class RelationshipListViewModel(
    private val targetUserId: String,
    val relationshipType: RelationshipType,
    private val socialRepository: SocialRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RelationshipListUiState())
    val uiState: StateFlow<RelationshipListUiState> = _uiState.asStateFlow()

    private var nextCursor: Long? = null

    val currentUserId: String?
        get() = (authRepository.authState.value as? AuthState.Authenticated)?.user?.uid

    init {
        loadInitial()
    }

    fun loadInitial() {
        val currId = currentUserId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )
            nextCursor = null

            try {
                val result = if (relationshipType == RelationshipType.FOLLOWERS) {
                    socialRepository.loadFollowersPage(
                        targetUserId = targetUserId,
                        currentUserId = currId,
                        pageSize = 20,
                        lastCreatedAt = null
                    )
                } else {
                    socialRepository.loadFollowingPage(
                        targetUserId = targetUserId,
                        currentUserId = currId,
                        pageSize = 20,
                        lastCreatedAt = null
                    )
                }

                result.onSuccess { page ->
                    nextCursor = page.nextCursor
                    _uiState.value = _uiState.value.copy(
                        users = page.users,
                        isLoading = false,
                        hasMore = page.hasMore,
                        errorMessage = null
                    )
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = error.message ?: "Failed to load ${relationshipType.name.lowercase()}."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            }
        }
    }

    fun loadNextPage() {
        if (_uiState.value.isLoading || _uiState.value.isLoadingMore || !_uiState.value.hasMore) {
            return
        }

        val currId = currentUserId
        val cursor = nextCursor

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMore = true)

            try {
                val result = if (relationshipType == RelationshipType.FOLLOWERS) {
                    socialRepository.loadFollowersPage(
                        targetUserId = targetUserId,
                        currentUserId = currId,
                        pageSize = 20,
                        lastCreatedAt = cursor
                    )
                } else {
                    socialRepository.loadFollowingPage(
                        targetUserId = targetUserId,
                        currentUserId = currId,
                        pageSize = 20,
                        lastCreatedAt = cursor
                    )
                }

                result.onSuccess { page ->
                    nextCursor = page.nextCursor
                    _uiState.value = _uiState.value.copy(
                        users = _uiState.value.users + page.users,
                        isLoadingMore = false,
                        hasMore = page.hasMore
                    )
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingMore = false,
                        errorMessage = error.message ?: "Failed to load more users."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            }
        }
    }

    fun toggleFollow(targetUser: PublicProfile) {
        val currId = currentUserId ?: run {
            _uiState.value = _uiState.value.copy(errorMessage = "You must be signed in to follow users.")
            return
        }

        if (currId == targetUser.uid) {
            return
        }

        if (_uiState.value.actionLoadingUids.contains(targetUser.uid)) {
            return
        }

        val previousFollowing = targetUser.isFollowing
        val targetFollowing = !previousFollowing

        // Optimistic update
        _uiState.value = _uiState.value.copy(
            users = _uiState.value.users.map {
                if (it.uid == targetUser.uid) it.copy(isFollowing = targetFollowing) else it
            },
            actionLoadingUids = _uiState.value.actionLoadingUids + targetUser.uid,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val result = if (targetFollowing) {
                    socialRepository.followUser(currId, targetUser.uid)
                } else {
                    socialRepository.unfollowUser(currId, targetUser.uid)
                }

                result.onSuccess {
                    _uiState.value = _uiState.value.copy(
                        actionLoadingUids = _uiState.value.actionLoadingUids - targetUser.uid
                    )
                }.onFailure { error ->
                    // Revert optimistic update
                    _uiState.value = _uiState.value.copy(
                        users = _uiState.value.users.map {
                            if (it.uid == targetUser.uid) it.copy(isFollowing = previousFollowing) else it
                        },
                        actionLoadingUids = _uiState.value.actionLoadingUids - targetUser.uid,
                        errorMessage = error.message ?: "Failed to update relationship."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    users = _uiState.value.users.map {
                        if (it.uid == targetUser.uid) it.copy(isFollowing = previousFollowing) else it
                    },
                    actionLoadingUids = _uiState.value.actionLoadingUids - targetUser.uid,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

class RelationshipListViewModelFactory(
    private val targetUserId: String,
    private val relationshipType: RelationshipType,
    private val socialRepository: SocialRepository = SocialRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RelationshipListViewModel::class.java)) {
            return RelationshipListViewModel(targetUserId, relationshipType, socialRepository, authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
