package com.example.feature.world

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.ui.module.ModuleCategory
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.module.VoidModuleRegistry
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.CommunityRepository
import com.example.feature.community.repository.LocalCommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.util.Locale

data class WorldUiState(
    val communities: List<Community> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ModuleCategory? = null,
    val onlyAvailableModules: Boolean = false,
    val showInterestsDialog: Boolean = false,
    val isLoadingCommunities: Boolean = true,
    val statusMessage: String? = null
) {
    fun filteredModules(allModules: List<VoidModule> = VoidModuleRegistry.allModules): List<VoidModule> {
        val query = searchQuery.trim().lowercase(Locale.ROOT)
        return allModules.filter { module ->
            val matchesCategory = selectedCategory == null || module.category == selectedCategory
            val matchesAvailability = !onlyAvailableModules || module.state == ModuleState.AVAILABLE
            val matchesQuery = query.isEmpty() ||
                module.displayName.lowercase(Locale.ROOT).contains(query) ||
                module.description.lowercase(Locale.ROOT).contains(query) ||
                module.category.displayName.lowercase(Locale.ROOT).contains(query) ||
                module.interestTags.any { it.lowercase(Locale.ROOT).contains(query) }
            matchesCategory && matchesAvailability && matchesQuery
        }
    }

    fun filteredCommunities(): List<Community> {
        val query = searchQuery.trim().lowercase(Locale.ROOT)
        if (query.isEmpty()) return communities
        return communities.filter { c ->
            c.name.lowercase(Locale.ROOT).contains(query) ||
                c.handle.lowercase(Locale.ROOT).contains(query) ||
                c.tagline.lowercase(Locale.ROOT).contains(query)
        }
    }
}

class WorldViewModel(
    private val userId: String,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorldUiState())
    val uiState: StateFlow<WorldUiState> = _uiState.asStateFlow()

    init {
        observeCommunities()
    }

    private fun observeCommunities() {
        viewModelScope.launch {
            communityRepository.getCommunities()
                .catch {
                    _uiState.value = _uiState.value.copy(isLoadingCommunities = false)
                }
                .collect { list ->
                    _uiState.value = _uiState.value.copy(
                        communities = list,
                        isLoadingCommunities = false
                    )
                }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun selectCategory(category: ModuleCategory?) {
        val next = if (_uiState.value.selectedCategory == category) null else category
        _uiState.value = _uiState.value.copy(selectedCategory = next)
    }

    fun toggleOnlyAvailable() {
        _uiState.value = _uiState.value.copy(onlyAvailableModules = !_uiState.value.onlyAvailableModules)
    }

    fun setShowInterestsDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showInterestsDialog = show)
    }

    fun toggleJoinCommunity(community: Community) {
        viewModelScope.launch {
            if (community.isMember) {
                communityRepository.leaveCommunity(community.id, userId)
                _uiState.value = _uiState.value.copy(statusMessage = "Left ${community.name}.")
            } else if (community.type == CommunityType.PRIVATE_GROUP) {
                communityRepository.requestJoinPrivateGroup(community.id, userId)
                _uiState.value = _uiState.value.copy(statusMessage = "Access requested for ${community.name}.")
            } else {
                communityRepository.joinCommunity(community.id, userId)
                _uiState.value = _uiState.value.copy(statusMessage = "Joined ${community.name}.")
            }
        }
    }

    fun clearFilters() {
        _uiState.value = _uiState.value.copy(
            searchQuery = "",
            selectedCategory = null,
            onlyAvailableModules = false
        )
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }
}

class WorldViewModelFactory(
    private val userId: String,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorldViewModel::class.java)) {
            return WorldViewModel(userId, communityRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
