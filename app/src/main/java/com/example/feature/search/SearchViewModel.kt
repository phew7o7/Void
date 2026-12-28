package com.example.feature.search

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.ui.module.ModuleState
import com.example.core.util.AuthRepositoryProvider
import com.example.core.util.PostRepositoryProvider
import com.example.core.util.SocialRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.SocialRepository
import com.example.domain.model.AuthState
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.CommunityRepository
import com.example.feature.community.repository.LocalCommunityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class SearchViewModel(
    private val socialRepository: SocialRepository,
    private val postRepository: PostRepository,
    private val communityRepository: CommunityRepository,
    private val authRepository: AuthRepository,
    private val searchHistoryRepository: SearchHistoryRepository? = null,
    private val debounceMs: Long = 350L
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SearchUiState(
            modules = SearchFilterEngine.filterModules(query = "", stateFilter = null)
        )
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var loadMorePeopleJob: Job? = null
    private var loadMorePostsJob: Job? = null
    private var retryPeopleJob: Job? = null
    private var retryPostsJob: Job? = null

    private var lastSearchedPeopleQuery: String? = null
    private var lastSearchedPostsQuery: String? = null

    init {
        observeCommunities()
        observeSearchHistory()
        loadSuggestedProfiles()
    }

    private fun currentUserId(): String? {
        return (authRepository.authState.value as? AuthState.Authenticated)?.user?.uid
    }

    private fun cancelActiveSearchCoroutines() {
        searchJob?.cancel()
        loadMorePeopleJob?.cancel()
        loadMorePostsJob?.cancel()
        retryPeopleJob?.cancel()
        retryPostsJob?.cancel()
    }

    private fun observeCommunities() {
        viewModelScope.launch {
            communityRepository.getCommunities()
                .catch { /* Keep previous list gracefully */ }
                .collect { list ->
                    val currentQuery = _uiState.value.query
                    _uiState.value = _uiState.value.copy(
                        allKnownCommunities = list,
                        communities = if (currentQuery.isBlank()) {
                            list
                        } else {
                            SearchFilterEngine.rankAndFilterCommunities(currentQuery, list)
                        }
                    )
                }
        }
    }

    private fun observeSearchHistory() {
        val repo = searchHistoryRepository ?: return
        val uid = currentUserId() ?: "default"
        viewModelScope.launch {
            repo.observeHistory(uid)
                .catch { /* Keep previous state gracefully */ }
                .collect { history ->
                    _uiState.value = _uiState.value.copy(
                        recentQueries = history.queries,
                        saveHistoryEnabled = history.saveEnabled
                    )
                }
        }
    }

    fun loadSuggestedProfiles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoadingSuggestions = true,
                suggestionsError = null
            )
            try {
                val result = socialRepository.getSuggestedPublicProfiles(
                    currentUserId = currentUserId(),
                    limit = 6
                )
                result.onSuccess { profiles ->
                    val cleanSuggestions = profiles
                        .distinctBy { it.uid }
                        .filter { it.uid.isNotBlank() && it.displayName.isNotBlank() && it.uid != currentUserId() }
                    _uiState.value = _uiState.value.copy(
                        suggestedProfiles = cleanSuggestions,
                        isLoadingSuggestions = false,
                        suggestionsError = null
                    )
                }.onFailure { error ->
                    _uiState.value = _uiState.value.copy(
                        isLoadingSuggestions = false,
                        suggestionsError = error.message ?: "Unable to load suggestions."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingSuggestions = false,
                    suggestionsError = e.message ?: "Unable to load suggestions."
                )
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        cancelActiveSearchCoroutines()
        val current = _uiState.value
        val normalizedNew = SearchFilterEngine.normalizeQuery(newQuery)
        val filteredModules = SearchFilterEngine.filterModules(newQuery, current.moduleStateFilter)
        val filteredCommunities = if (normalizedNew.isBlank()) {
            current.allKnownCommunities
        } else {
            SearchFilterEngine.rankAndFilterCommunities(newQuery, current.allKnownCommunities)
        }

        if (normalizedNew.isBlank()) {
            lastSearchedPeopleQuery = null
            lastSearchedPostsQuery = null
            _uiState.value = current.copy(
                query = newQuery.ifEmpty { "" },
                people = SectionSearchState(),
                posts = SectionSearchState(),
                communities = filteredCommunities,
                modules = filteredModules,
                hasSearched = false
            )
            return
        }

        // Preserve query text as typed while clearing stale remote section completion flag if query text changed
        val queryChanged = SearchFilterEngine.normalizeQuery(current.query) != normalizedNew
        _uiState.value = current.copy(
            query = newQuery,
            communities = filteredCommunities,
            modules = filteredModules,
            people = if (queryChanged && lastSearchedPeopleQuery != normalizedNew) {
                current.people.copy(errorMessage = null)
            } else current.people,
            posts = if (queryChanged && lastSearchedPostsQuery != normalizedNew) {
                current.posts.copy(errorMessage = null)
            } else current.posts
        )

        searchJob = viewModelScope.launch {
            if (debounceMs > 0L) {
                delay(debounceMs)
            }
            executeSearch(normalizedNew, recordHistory = false)
        }
    }

    fun submitSearch() {
        val currentQuery = SearchFilterEngine.normalizeQuery(_uiState.value.query)
        if (currentQuery.isBlank()) return
        cancelActiveSearchCoroutines()
        recordQueryInHistory(currentQuery)
        searchJob = viewModelScope.launch {
            executeSearch(currentQuery, recordHistory = false)
        }
    }

    fun selectRecentQuery(recentQuery: String) {
        val normalized = SearchFilterEngine.normalizeQuery(recentQuery)
        if (normalized.isBlank()) return
        cancelActiveSearchCoroutines()
        val current = _uiState.value
        val filteredModules = SearchFilterEngine.filterModules(normalized, current.moduleStateFilter)
        val filteredCommunities = SearchFilterEngine.rankAndFilterCommunities(normalized, current.allKnownCommunities)

        _uiState.value = current.copy(
            query = normalized,
            communities = filteredCommunities,
            modules = filteredModules
        )
        recordQueryInHistory(normalized)
        searchJob = viewModelScope.launch {
            executeSearch(normalized, recordHistory = false)
        }
    }

    fun recordCurrentQueryForResultClick() {
        val currentQuery = SearchFilterEngine.normalizeQuery(_uiState.value.query)
        if (currentQuery.isNotBlank()) {
            recordQueryInHistory(currentQuery)
        }
    }

    private fun recordQueryInHistory(query: String) {
        val uid = currentUserId() ?: "default"
        searchHistoryRepository?.recordQuery(uid, query)
    }

    fun removeRecentQuery(query: String) {
        val uid = currentUserId() ?: "default"
        searchHistoryRepository?.removeQuery(uid, query)
    }

    fun requestClearSearchHistory() {
        _uiState.value = _uiState.value.copy(showClearHistoryConfirmation = true)
    }

    fun dismissClearSearchHistory() {
        _uiState.value = _uiState.value.copy(showClearHistoryConfirmation = false)
    }

    fun confirmClearSearchHistory() {
        clearSearchHistory()
    }

    fun clearSearchHistory() {
        val uid = currentUserId() ?: "default"
        searchHistoryRepository?.clearHistory(uid)
        _uiState.value = _uiState.value.copy(
            showClearHistoryConfirmation = false,
            statusMessage = "Search history cleared."
        )
    }

    fun setSaveHistoryEnabled(enabled: Boolean) {
        val uid = currentUserId() ?: "default"
        searchHistoryRepository?.setSaveEnabled(uid, enabled)
        _uiState.value = _uiState.value.copy(
            statusMessage = if (enabled) "Recent search history enabled." else "Search history paused and cleared."
        )
    }

    fun clearQuery() {
        cancelActiveSearchCoroutines()
        lastSearchedPeopleQuery = null
        lastSearchedPostsQuery = null
        val current = _uiState.value
        _uiState.value = current.copy(
            query = "",
            people = SectionSearchState(),
            posts = SectionSearchState(),
            communities = current.allKnownCommunities,
            modules = SearchFilterEngine.filterModules("", current.moduleStateFilter),
            hasSearched = false
        )
    }

    fun selectCategory(category: SearchCategory) {
        val previous = _uiState.value
        if (previous.selectedCategory == category) return
        _uiState.value = previous.copy(selectedCategory = category)

        val query = SearchFilterEngine.normalizeQuery(previous.query)
        if (query.isNotBlank()) {
            val needsPeople = (category == SearchCategory.ALL || category == SearchCategory.PEOPLE) &&
                lastSearchedPeopleQuery != query &&
                previous.people.errorMessage == null &&
                !previous.people.isLoading
            val needsPosts = (category == SearchCategory.ALL || category == SearchCategory.POSTS) &&
                lastSearchedPostsQuery != query &&
                previous.posts.errorMessage == null &&
                !previous.posts.isLoading

            if (needsPeople || needsPosts) {
                searchJob?.cancel()
                searchJob = viewModelScope.launch {
                    coroutineScope {
                        val peopleJob = if (needsPeople) async { fetchPeoplePage(query, reset = true) } else null
                        val postsJob = if (needsPosts) async { fetchPostsPage(query, reset = true) } else null
                        peopleJob?.await()
                        postsJob?.await()
                    }
                }
            }
        }
    }

    fun setModuleStateFilter(stateFilter: ModuleState?) {
        val current = _uiState.value
        val next = if (current.moduleStateFilter == stateFilter) null else stateFilter
        _uiState.value = current.copy(
            moduleStateFilter = next,
            modules = SearchFilterEngine.filterModules(current.query, next)
        )
    }

    fun retryActiveSearch() {
        val query = SearchFilterEngine.normalizeQuery(_uiState.value.query)
        if (query.isBlank()) {
            loadSuggestedProfiles()
            return
        }
        lastSearchedPeopleQuery = null
        lastSearchedPostsQuery = null
        cancelActiveSearchCoroutines()
        searchJob = viewModelScope.launch {
            executeSearch(query, recordHistory = false)
        }
    }

    fun retryPeople() {
        val query = SearchFilterEngine.normalizeQuery(_uiState.value.query)
        if (query.isBlank() || _uiState.value.people.isLoading) return
        lastSearchedPeopleQuery = null
        loadMorePeopleJob?.cancel()
        retryPeopleJob?.cancel()
        retryPeopleJob = viewModelScope.launch {
            fetchPeoplePage(query, reset = true)
        }
    }

    fun retryPosts() {
        val query = SearchFilterEngine.normalizeQuery(_uiState.value.query)
        if (query.isBlank() || _uiState.value.posts.isLoading) return
        lastSearchedPostsQuery = null
        loadMorePostsJob?.cancel()
        retryPostsJob?.cancel()
        retryPostsJob = viewModelScope.launch {
            fetchPostsPage(query, reset = true)
        }
    }

    fun loadMorePeople() {
        val state = _uiState.value
        val query = SearchFilterEngine.normalizeQuery(state.query)
        if (query.isBlank() ||
            loadMorePeopleJob?.isActive == true ||
            state.people.isLoading ||
            state.people.isLoadingMore ||
            !state.people.hasMore
        ) return

        loadMorePeopleJob = viewModelScope.launch {
            fetchPeoplePage(query, reset = false)
        }
    }

    fun loadMorePosts() {
        val state = _uiState.value
        val query = SearchFilterEngine.normalizeQuery(state.query)
        if (query.isBlank() ||
            loadMorePostsJob?.isActive == true ||
            state.posts.isLoading ||
            state.posts.isLoadingMore ||
            !state.posts.hasMore
        ) return

        loadMorePostsJob = viewModelScope.launch {
            fetchPostsPage(query, reset = false)
        }
    }

    fun toggleJoinCommunity(community: Community) {
        val uid = currentUserId() ?: "default_user"
        viewModelScope.launch {
            if (community.isMember) {
                communityRepository.leaveCommunity(community.id, uid)
                _uiState.value = _uiState.value.copy(statusMessage = "Left ${community.name}.")
            } else if (community.type == CommunityType.PRIVATE_GROUP) {
                communityRepository.requestJoinPrivateGroup(community.id, uid)
                _uiState.value = _uiState.value.copy(statusMessage = "Access requested for ${community.name}.")
            } else {
                communityRepository.joinCommunity(community.id, uid)
                _uiState.value = _uiState.value.copy(statusMessage = "Joined ${community.name}.")
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    private suspend fun executeSearch(rawQuery: String, recordHistory: Boolean) {
        val normalized = SearchFilterEngine.normalizeQuery(rawQuery)
        if (normalized.isBlank()) return
        if (recordHistory) {
            recordQueryInHistory(normalized)
        }

        val category = _uiState.value.selectedCategory
        val includePeople = category == SearchCategory.ALL || category == SearchCategory.PEOPLE
        val includePosts = category == SearchCategory.ALL || category == SearchCategory.POSTS

        _uiState.value = _uiState.value.copy(
            communities = SearchFilterEngine.rankAndFilterCommunities(normalized, _uiState.value.allKnownCommunities),
            modules = SearchFilterEngine.filterModules(normalized, _uiState.value.moduleStateFilter),
            hasSearched = true
        )

        coroutineScope {
            val peopleDeferred = if (includePeople) {
                async { fetchPeoplePage(normalized, reset = true) }
            } else null
            val postsDeferred = if (includePosts) {
                async { fetchPostsPage(normalized, reset = true) }
            } else null

            peopleDeferred?.await()
            postsDeferred?.await()
        }
    }

    private suspend fun fetchPeoplePage(query: String, reset: Boolean) {
        val uid = currentUserId()
        val cursor = if (reset) null else _uiState.value.people.nextCursor
        val peopleLimit = if (_uiState.value.selectedCategory == SearchCategory.ALL) 10 else 15

        _uiState.value = _uiState.value.copy(
            people = _uiState.value.people.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                errorMessage = null
            )
        )

        try {
            val result = socialRepository.searchUsersPage(
                query = query,
                currentUserId = uid,
                pageSize = peopleLimit,
                cursorDisplayNameLowercase = cursor
            )
            if (SearchFilterEngine.normalizeQuery(_uiState.value.query) != query) return

            result.onSuccess { page ->
                lastSearchedPeopleQuery = query
                val mergedRaw = if (reset) {
                    page.users
                } else {
                    (_uiState.value.people.items + page.users).distinctBy { it.uid }
                }
                val ranked = SearchFilterEngine.rankAndFilterPeople(query, mergedRaw)
                _uiState.value = _uiState.value.copy(
                    people = SectionSearchState(
                        items = ranked,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                        hasSearched = true,
                        nextCursor = page.nextCursor,
                        hasMore = page.hasMore
                    )
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    people = _uiState.value.people.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = error.message ?: "Failed to search people.",
                        hasSearched = true
                    )
                )
            }
        } catch (e: CancellationException) {
            if (SearchFilterEngine.normalizeQuery(_uiState.value.query) == query) {
                _uiState.value = _uiState.value.copy(
                    people = _uiState.value.people.copy(isLoading = false, isLoadingMore = false)
                )
            }
            throw e
        } catch (e: Exception) {
            if (SearchFilterEngine.normalizeQuery(_uiState.value.query) != query) return
            _uiState.value = _uiState.value.copy(
                people = _uiState.value.people.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = e.message ?: "Unexpected error searching people.",
                    hasSearched = true
                )
            )
        }
    }

    private suspend fun fetchPostsPage(query: String, reset: Boolean) {
        val uid = currentUserId()
        val cursor = if (reset) null else _uiState.value.posts.nextCursor
        val currentScanned = if (reset) 0 else _uiState.value.posts.scannedCount
        val pageSize = if (_uiState.value.selectedCategory == SearchCategory.ALL) 25 else 30

        _uiState.value = _uiState.value.copy(
            posts = _uiState.value.posts.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                errorMessage = null
            )
        )

        try {
            val result = postRepository.searchRecentPosts(
                query = query,
                currentUserId = uid,
                pageSize = pageSize,
                cursorCreatedAt = cursor
            )
            if (SearchFilterEngine.normalizeQuery(_uiState.value.query) != query) return

            result.onSuccess { page ->
                lastSearchedPostsQuery = query
                val mergedRaw = if (reset) {
                    page.posts
                } else {
                    (_uiState.value.posts.items + page.posts).distinctBy { it.id }
                }
                val ranked = SearchFilterEngine.rankAndFilterPosts(query, mergedRaw)
                _uiState.value = _uiState.value.copy(
                    posts = SectionSearchState(
                        items = ranked,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                        hasSearched = true,
                        nextCursor = page.nextCursorCreatedAt,
                        hasMore = page.hasMore,
                        scannedCount = currentScanned + page.scannedCount
                    )
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    posts = _uiState.value.posts.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = error.message ?: "Failed to search posts.",
                        hasSearched = true
                    )
                )
            }
        } catch (e: CancellationException) {
            if (SearchFilterEngine.normalizeQuery(_uiState.value.query) == query) {
                _uiState.value = _uiState.value.copy(
                    posts = _uiState.value.posts.copy(isLoading = false, isLoadingMore = false)
                )
            }
            throw e
        } catch (e: Exception) {
            if (SearchFilterEngine.normalizeQuery(_uiState.value.query) != query) return
            _uiState.value = _uiState.value.copy(
                posts = _uiState.value.posts.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = e.message ?: "Unexpected error searching posts.",
                    hasSearched = true
                )
            )
        }
    }
}

class SearchViewModelFactory(
    private val context: Context? = null,
    private val socialRepository: SocialRepository = SocialRepositoryProvider.instance,
    private val postRepository: PostRepository = PostRepositoryProvider.instance,
    private val communityRepository: CommunityRepository = LocalCommunityRepository.instance,
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            val historyRepo = context?.let { LocalSearchHistoryRepository(it) }
            return SearchViewModel(
                socialRepository = socialRepository,
                postRepository = postRepository,
                communityRepository = communityRepository,
                authRepository = authRepository,
                searchHistoryRepository = historyRepo
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
