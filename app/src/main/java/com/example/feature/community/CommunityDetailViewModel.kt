package com.example.feature.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.Post
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMember
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.CommunityRepository
import com.example.feature.community.repository.LocalCommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CommunityDetailUiState(
    val community: Community? = null,
    val selectedTab: Int = 0,
    val posts: List<Post> = emptyList(),
    val members: List<CommunityMember> = emptyList(),
    val isLoading: Boolean = true,
    val isModerator: Boolean = false,
    val userMessage: String? = null,
    val inFlightLikePostIds: Set<String> = emptySet()
)

class CommunityDetailViewModel(
    private val communityId: String,
    private val userId: String,
    private val repository: CommunityRepository = LocalCommunityRepository.instance
) : ViewModel() {

    private val _uiState = MutableStateFlow(CommunityDetailUiState())
    val uiState: StateFlow<CommunityDetailUiState> = _uiState.asStateFlow()

    init {
        loadCommunity()
    }

    private fun loadCommunity() {
        viewModelScope.launch {
            repository.getCommunity(communityId).collect { community ->
                _uiState.value = _uiState.value.copy(
                    community = community,
                    isLoading = false
                )
            }
        }

        viewModelScope.launch {
            repository.getCommunityPosts(communityId).collect { posts ->
                _uiState.value = _uiState.value.copy(posts = posts)
            }
        }

        viewModelScope.launch {
            repository.getCommunityMembers(communityId).collect { members ->
                _uiState.value = _uiState.value.copy(
                    members = members,
                    isModerator = members.any { it.userId == userId && (it.role.name == "FOUNDER" || it.role.name == "MODERATOR") }
                )
            }
        }
    }

    fun selectTab(index: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = index)
    }

    fun toggleMembership() {
        val comm = _uiState.value.community ?: return
        viewModelScope.launch {
            if (comm.isMember) {
                repository.leaveCommunity(comm.id, userId)
                _uiState.value = _uiState.value.copy(userMessage = "Departed ${comm.name}.")
            } else if (comm.type == CommunityType.PRIVATE_GROUP) {
                repository.requestJoinPrivateGroup(comm.id, userId)
                _uiState.value = _uiState.value.copy(userMessage = "Access request transmitted.")
            } else {
                repository.joinCommunity(comm.id, userId)
                _uiState.value = _uiState.value.copy(userMessage = "Attuned to ${comm.name}.")
            }
        }
    }

    fun toggleLikePost(post: Post) {
        if (_uiState.value.inFlightLikePostIds.contains(post.id)) return
        _uiState.value = _uiState.value.copy(
            inFlightLikePostIds = _uiState.value.inFlightLikePostIds + post.id
        )
        viewModelScope.launch {
            try {
                repository.toggleLikeCommunityPost(communityId, post.id, userId)
                    .onFailure { err ->
                        _uiState.value = _uiState.value.copy(
                            userMessage = err.message ?: "Unable to react to transmission."
                        )
                    }
            } finally {
                _uiState.value = _uiState.value.copy(
                    inFlightLikePostIds = _uiState.value.inFlightLikePostIds - post.id
                )
            }
        }
    }

    fun showFeedback(message: String) {
        _uiState.value = _uiState.value.copy(userMessage = message)
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(userMessage = null)
    }
}

class CommunityDetailViewModelFactory(
    private val communityId: String,
    private val userId: String,
    private val repository: CommunityRepository = LocalCommunityRepository.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CommunityDetailViewModel::class.java)) {
            return CommunityDetailViewModel(communityId, userId, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
