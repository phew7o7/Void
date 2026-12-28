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

data class PublicProfileUiState(
    val profile: PublicProfile? = null,
    val isFollowing: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val isSelf: Boolean = false,
    val isLoading: Boolean = true,
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null
)

class PublicProfileViewModel(
    private val targetUserId: String,
    private val socialRepository: SocialRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PublicProfileUiState())
    val uiState: StateFlow<PublicProfileUiState> = _uiState.asStateFlow()

    private val currentUserId: String?
        get() = (authRepository.authState.value as? AuthState.Authenticated)?.user?.uid

    init {
        loadProfile()
    }

    fun loadProfile() {
        val currId = currentUserId
        val isSelf = currId != null && currId == targetUserId

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isSelf = isSelf,
                errorMessage = null
            )

            try {
                val result = socialRepository.getPublicProfile(targetUserId, currId)
                result.onSuccess { publicProfile ->
                    _uiState.value = _uiState.value.copy(
                        profile = publicProfile,
                        isFollowing = publicProfile.isFollowing,
                        followersCount = publicProfile.followersCount,
                        followingCount = publicProfile.followingCount,
                        isSelf = isSelf,
                        isLoading = false,
                        errorMessage = null
                    )
                    // If not self, listen to real-time follow status
                    if (!isSelf && currId != null) {
                        observeFollowState(currId)
                    }
                }.onFailure { exception ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = exception.message ?: "Failed to load profile."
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

    private fun observeFollowState(currId: String) {
        viewModelScope.launch {
            socialRepository.observeFollowState(currId, targetUserId).collect { isFollowing ->
                _uiState.value = _uiState.value.copy(isFollowing = isFollowing)
            }
        }
    }

    fun toggleFollow() {
        val currId = currentUserId ?: run {
            _uiState.value = _uiState.value.copy(errorMessage = "You must be signed in to follow.")
            return
        }

        if (_uiState.value.isSelf) {
            _uiState.value = _uiState.value.copy(errorMessage = "You cannot follow yourself.")
            return
        }

        if (_uiState.value.isActionLoading) {
            return
        }

        val previousFollowing = _uiState.value.isFollowing
        val previousFollowersCount = _uiState.value.followersCount
        val targetFollowing = !previousFollowing
        val targetFollowersCount = if (targetFollowing) previousFollowersCount + 1 else (previousFollowersCount - 1).coerceAtLeast(0)

        // Optimistic update
        _uiState.value = _uiState.value.copy(
            isFollowing = targetFollowing,
            followersCount = targetFollowersCount,
            isActionLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val result = if (targetFollowing) {
                    socialRepository.followUser(currId, targetUserId)
                } else {
                    socialRepository.unfollowUser(currId, targetUserId)
                }

                result.onSuccess {
                    _uiState.value = _uiState.value.copy(isActionLoading = false)
                }.onFailure { error ->
                    // Revert optimistic update
                    _uiState.value = _uiState.value.copy(
                        isFollowing = previousFollowing,
                        followersCount = previousFollowersCount,
                        isActionLoading = false,
                        errorMessage = error.message ?: "Failed to update relationship."
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isFollowing = previousFollowing,
                    followersCount = previousFollowersCount,
                    isActionLoading = false,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}

class PublicProfileViewModelFactory(
    private val targetUserId: String,
    private val socialRepository: SocialRepository = SocialRepositoryProvider.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PublicProfileViewModel::class.java)) {
            return PublicProfileViewModel(targetUserId, socialRepository, authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
