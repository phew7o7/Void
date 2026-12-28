package com.example.feature.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.CommunityRepository
import com.example.feature.community.repository.LocalCommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

enum class CommunityFilter {
    ALL,
    PUBLIC,
    PRIVATE,
    JOINED
}

data class CommunityHubUiState(
    val communities: List<Community> = emptyList(),
    val searchQuery: String = "",
    val filter: CommunityFilter = CommunityFilter.ALL,
    val isLoading: Boolean = false,
    val userMessage: String? = null
)

class CommunityHubViewModel(
    private val userId: String,
    private val repository: CommunityRepository = LocalCommunityRepository.instance
) : ViewModel() {

    private val _uiState = MutableStateFlow(CommunityHubUiState(isLoading = true))
    val uiState: StateFlow<CommunityHubUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getCommunities().collect { list ->
                _uiState.value = _uiState.value.copy(
                    communities = list,
                    isLoading = false
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun selectFilter(filter: CommunityFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun toggleJoin(community: Community) {
        viewModelScope.launch {
            if (community.isMember) {
                repository.leaveCommunity(community.id, userId)
                _uiState.value = _uiState.value.copy(userMessage = "Departed ${community.name}.")
            } else if (community.type == CommunityType.PRIVATE_GROUP) {
                repository.requestJoinPrivateGroup(community.id, userId)
                _uiState.value = _uiState.value.copy(userMessage = "Access request transmitted to ${community.name}.")
            } else {
                repository.joinCommunity(community.id, userId)
                _uiState.value = _uiState.value.copy(userMessage = "Attuned to ${community.name} sector.")
            }
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(userMessage = null)
    }

    fun getFilteredCommunities(): List<Community> {
        val state = _uiState.value
        val q = state.searchQuery.trim().lowercase(Locale.ROOT)
        return state.communities.filter { c ->
            val matchesFilter = when (state.filter) {
                CommunityFilter.ALL -> true
                CommunityFilter.PUBLIC -> c.type == CommunityType.PUBLIC_COMMUNITY
                CommunityFilter.PRIVATE -> c.type == CommunityType.PRIVATE_GROUP
                CommunityFilter.JOINED -> c.isMember || c.membershipStatus == CommunityMembershipStatus.JOINED
            }
            val matchesSearch = q.isEmpty() ||
                    c.name.lowercase(Locale.ROOT).contains(q) ||
                    c.handle.lowercase(Locale.ROOT).contains(q) ||
                    c.tagline.lowercase(Locale.ROOT).contains(q)

            matchesFilter && matchesSearch
        }
    }
}

class CommunityHubViewModelFactory(
    private val userId: String,
    private val repository: CommunityRepository = LocalCommunityRepository.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CommunityHubViewModel::class.java)) {
            return CommunityHubViewModel(userId, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
