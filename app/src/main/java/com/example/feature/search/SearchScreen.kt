package com.example.feature.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.module.ModuleDetailDialog
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import com.example.data.settings.ModulePreferencesState
import com.example.domain.model.Post
import com.example.domain.model.PublicProfile
import com.example.feature.community.model.Community
import com.example.feature.search.components.ClearSearchHistoryDialog
import com.example.feature.search.components.ModuleAvailabilityFilterBar
import com.example.feature.search.components.SearchCommunityCard
import com.example.feature.search.components.SearchEmptyCard
import com.example.feature.search.components.SearchModuleCard
import com.example.feature.search.components.SearchPersonCard
import com.example.feature.search.components.SearchPostCard
import com.example.feature.search.components.SearchSectionErrorCard
import com.example.feature.search.components.SearchSectionHeader
import com.example.feature.search.components.SearchSectionLoadingCard
import com.example.feature.search.components.searchDiscoveryHomeItems
import com.example.feature.world.discovery.WorldDiscoveryEngine
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    modulePreferencesState: ModulePreferencesState,
    recentFeedPosts: List<Post>,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToPost: (String) -> Unit,
    onNavigateToCommunity: (String) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onRecordModuleOpened: (String) -> Unit,
    onTogglePinModule: (String) -> Unit,
    onTogglePersonalizeDiscovery: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SearchContent(
        uiState = uiState,
        modulePreferencesState = modulePreferencesState,
        recentFeedPosts = recentFeedPosts,
        onQueryChange = viewModel::onQueryChange,
        onSubmitSearch = viewModel::submitSearch,
        onClearQuery = viewModel::clearQuery,
        onSelectCategory = viewModel::selectCategory,
        onSelectRecentQuery = viewModel::selectRecentQuery,
        onRemoveRecentQuery = viewModel::removeRecentQuery,
        onClearHistory = viewModel::confirmClearSearchHistory,
        onRequestClearHistory = viewModel::requestClearSearchHistory,
        onDismissClearHistory = viewModel::dismissClearSearchHistory,
        onToggleSaveHistory = viewModel::setSaveHistoryEnabled,
        onToggleAvailableModulesOnly = {
            viewModel.setModuleStateFilter(ModuleState.AVAILABLE)
        },
        onTogglePersonalizeDiscovery = onTogglePersonalizeDiscovery,
        onPersonClick = { profile ->
            viewModel.recordCurrentQueryForResultClick()
            onNavigateToProfile(profile.uid)
        },
        onPostClick = { post ->
            viewModel.recordCurrentQueryForResultClick()
            onNavigateToPost(post.id)
        },
        onCommunityClick = { community ->
            viewModel.recordCurrentQueryForResultClick()
            onNavigateToCommunity(community.id)
        },
        onToggleJoinCommunity = viewModel::toggleJoinCommunity,
        onOpenAvailableModule = { module ->
            viewModel.recordCurrentQueryForResultClick()
            onRecordModuleOpened(module.id)
            onNavigateToRoute(module.route)
        },
        onTogglePinModule = onTogglePinModule,
        onLoadMorePeople = viewModel::loadMorePeople,
        onLoadMorePosts = viewModel::loadMorePosts,
        onRetryPeople = viewModel::retryPeople,
        onRetryPosts = viewModel::retryPosts,
        onRetrySuggestions = viewModel::loadSuggestedProfiles,
        onClearStatusMessage = viewModel::clearStatusMessage,
        modifier = modifier
    )
}

@Composable
fun SearchContent(
    uiState: SearchUiState,
    modulePreferencesState: ModulePreferencesState,
    recentFeedPosts: List<Post> = emptyList(),
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onSelectCategory: (SearchCategory) -> Unit,
    onSelectRecentQuery: (String) -> Unit,
    onRemoveRecentQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRequestClearHistory: () -> Unit = onClearHistory,
    onDismissClearHistory: () -> Unit = {},
    onToggleSaveHistory: (Boolean) -> Unit,
    onToggleAvailableModulesOnly: () -> Unit,
    onTogglePersonalizeDiscovery: (Boolean) -> Unit,
    onPersonClick: (PublicProfile) -> Unit,
    onPostClick: (Post) -> Unit,
    onCommunityClick: (Community) -> Unit,
    onToggleJoinCommunity: (Community) -> Unit,
    onOpenAvailableModule: (VoidModule) -> Unit,
    onTogglePinModule: (String) -> Unit,
    onLoadMorePeople: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRetryPeople: () -> Unit,
    onRetryPosts: () -> Unit,
    onRetrySuggestions: () -> Unit,
    onClearStatusMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current
    val motion = LocalVoidMotion.current
    val focusManager = LocalFocusManager.current

    var inspectedModule by remember { mutableStateOf<VoidModule?>(null) }

    val listStateKey = "${uiState.isQueryBlank}_${uiState.selectedCategory.name}"
    val listState = rememberSaveable(listStateKey, saver = LazyListState.Saver) {
        LazyListState()
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2800L)
            onClearStatusMessage()
        }
    }

    BackHandler(enabled = inspectedModule != null || uiState.showClearHistoryConfirmation) {
        when {
            inspectedModule != null -> inspectedModule = null
            uiState.showClearHistoryConfirmation -> onDismissClearHistory()
        }
    }

    val recommendations = remember(modulePreferencesState, uiState.allKnownCommunities) {
        WorldDiscoveryEngine.computeRecommendations(
            preferences = modulePreferencesState,
            communities = uiState.allKnownCommunities,
            maxModules = 4,
            maxCommunities = 3
        )
    }

    val handleModuleSelection: (VoidModule) -> Unit = { module ->
        if (module.state == ModuleState.AVAILABLE && module.isNavigable) {
            onOpenAvailableModule(module)
        } else {
            inspectedModule = module
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("search_screen_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = spacing.screenHorizontal)
        ) {
            Spacer(modifier = Modifier.height(spacing.sm))

            // Header strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VOID // SEARCH",
                        style = typography.labelSmall,
                        color = colors.accentBright,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = if (uiState.isQueryBlank) {
                            "Unified Discovery"
                        } else {
                            "Results for \"${SearchFilterEngine.normalizeQuery(uiState.query)}\""
                        },
                        style = typography.headlineSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.sm))

            // Transient status banner
            AnimatedVisibility(
                visible = uiState.statusMessage != null,
                enter = fadeIn(motion.fadeSpec()) + expandVertically(motion.finiteSpatialSpec()),
                exit = fadeOut(motion.fadeSpec()) + shrinkVertically(motion.finiteSpatialSpec())
            ) {
                uiState.statusMessage?.let { msg ->
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = spacing.sm)
                            .testTag("search_status_banner"),
                        shape = shapes.cornerMedium,
                        border = borders.accent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                style = typography.bodySmall,
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearStatusMessage,
                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss notification",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Glass Search Bar
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = shapes.inputField,
                border = borders.standard
            ) {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                    placeholder = {
                        Text(
                            text = "Search people, posts, communities, sectors...",
                            style = typography.bodyMedium,
                            color = colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search VOID",
                            tint = colors.accentBright
                        )
                    },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onClearQuery()
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search query",
                                    tint = colors.secondaryText
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            onSubmitSearch()
                        }
                    ),
                    textStyle = typography.bodyLarge.copy(color = colors.primaryText),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = colors.accentBright,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )
            }

            Spacer(modifier = Modifier.height(spacing.sm))

            // Unified Category Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_category_row")
            ) {
                items(
                    items = SearchCategory.entries,
                    key = { it.name }
                ) { category ->
                    val isSelected = uiState.selectedCategory == category
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 64.dp, minHeight = 48.dp)
                            .clip(shapes.chip)
                            .background(
                                if (isSelected) colors.accentContainer else colors.glassSurface.copy(alpha = 0.65f)
                            )
                            .border(
                                border = if (isSelected) borders.accent else borders.subtle,
                                shape = shapes.chip
                            )
                            .clickable(role = Role.Tab) { onSelectCategory(category) }
                            .semantics {
                                selected = isSelected
                                contentDescription = "${category.label} category"
                            }
                            .testTag("search_category_${category.name.lowercase()}")
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = category.label,
                            style = typography.labelLarge,
                            color = if (isSelected) colors.primaryText else colors.secondaryText,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.sm))

            // Main Content Area with category-scoped scroll restoration
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag(if (uiState.isQueryBlank) "search_discovery_home" else "search_results_list"),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp)
            ) {
                if (uiState.isQueryBlank) {
                    searchDiscoveryHomeItems(
                        uiState = uiState,
                        recommendations = recommendations,
                        modulePreferencesState = modulePreferencesState,
                        recentFeedPosts = recentFeedPosts,
                        onSelectRecentQuery = onSelectRecentQuery,
                        onRemoveRecentQuery = onRemoveRecentQuery,
                        onRequestClearHistory = onRequestClearHistory,
                        onToggleSaveHistory = onToggleSaveHistory,
                        onTogglePersonalizeDiscovery = onTogglePersonalizeDiscovery,
                        onSelectCategory = onSelectCategory,
                        onToggleAvailableModulesOnly = onToggleAvailableModulesOnly,
                        onModuleClick = handleModuleSelection,
                        onCommunityClick = onCommunityClick,
                        onToggleJoinCommunity = onToggleJoinCommunity,
                        onPersonClick = onPersonClick,
                        onPostClick = onPostClick,
                        onRetrySuggestions = onRetrySuggestions
                    )
                } else {
                    searchResultsItems(
                        uiState = uiState,
                        onSelectCategory = onSelectCategory,
                        onToggleAvailableModulesOnly = onToggleAvailableModulesOnly,
                        onModuleClick = handleModuleSelection,
                        onCommunityClick = onCommunityClick,
                        onToggleJoinCommunity = onToggleJoinCommunity,
                        onPersonClick = onPersonClick,
                        onPostClick = onPostClick,
                        onLoadMorePeople = onLoadMorePeople,
                        onLoadMorePosts = onLoadMorePosts,
                        onRetryPeople = onRetryPeople,
                        onRetryPosts = onRetryPosts
                    )
                }
            }
        }

        // Clear-history confirmation modal
        if (uiState.showClearHistoryConfirmation) {
            ClearSearchHistoryDialog(
                onConfirm = onClearHistory,
                onDismiss = onDismissClearHistory
            )
        }

        // Module Detail Dialog for coming-soon / setup-required sectors
        inspectedModule?.let { module ->
            ModuleDetailDialog(
                module = module,
                isPinned = modulePreferencesState.pinnedModuleIds.contains(module.id),
                onTogglePin = { onTogglePinModule(module.id) },
                onOpenModule = if (module.state == ModuleState.AVAILABLE && module.isNavigable) {
                    { selected -> onOpenAvailableModule(selected) }
                } else null,
                onDismiss = { inspectedModule = null }
            )
        }
    }
}

private fun LazyListScope.searchResultsItems(
    uiState: SearchUiState,
    onSelectCategory: (SearchCategory) -> Unit,
    onToggleAvailableModulesOnly: () -> Unit,
    onModuleClick: (VoidModule) -> Unit,
    onCommunityClick: (Community) -> Unit,
    onToggleJoinCommunity: (Community) -> Unit,
    onPersonClick: (PublicProfile) -> Unit,
    onPostClick: (Post) -> Unit,
    onLoadMorePeople: () -> Unit,
    onLoadMorePosts: () -> Unit,
    onRetryPeople: () -> Unit,
    onRetryPosts: () -> Unit
) {
    val cleanQuery = SearchFilterEngine.normalizeQuery(uiState.query)

    when (uiState.selectedCategory) {
        SearchCategory.ALL -> {
            val allRemoteFinished = uiState.people.hasSearched && uiState.posts.hasSearched
            val allNoErrors = uiState.people.errorMessage == null && uiState.posts.errorMessage == null

            if (uiState.hasSearched &&
                allRemoteFinished &&
                allNoErrors &&
                !uiState.isAnyCategoryLoading &&
                uiState.totalResultCount == 0
            ) {
                item(key = "all_no_results") {
                    SearchEmptyCard(
                        title = "No matching results",
                        subtitle = "No people, scanned recent posts (${uiState.posts.scannedCount}), communities, or VOID sectors matched \"$cleanQuery\".",
                        testTag = "search_no_results"
                    )
                }
                return
            }

            // 1. Sectors (Modules)
            if (uiState.modules.isNotEmpty()) {
                item(key = "all_modules_header") {
                    SearchSectionHeader(
                        title = "Sectors",
                        subtitle = "${uiState.modules.size} matching",
                        actionLabel = if (uiState.modules.size > 3) "See all (${uiState.modules.size})" else "Modules",
                        onActionClick = { onSelectCategory(SearchCategory.MODULES) },
                        actionTestTag = "search_see_all_modules"
                    )
                }
                items(
                    items = uiState.modules.take(3),
                    key = { "all_mod_${it.id}" }
                ) { module ->
                    SearchModuleCard(module = module, onClick = { onModuleClick(module) })
                }
            }

            // 2. Communities
            if (uiState.communities.isNotEmpty()) {
                item(key = "all_communities_header") {
                    SearchSectionHeader(
                        title = "Communities",
                        subtitle = "${uiState.communities.size} matching",
                        actionLabel = if (uiState.communities.size > 3) "See all (${uiState.communities.size})" else "Communities",
                        onActionClick = { onSelectCategory(SearchCategory.COMMUNITIES) },
                        actionTestTag = "search_see_all_communities"
                    )
                }
                items(
                    items = uiState.communities.take(3),
                    key = { "all_comm_${it.id}" }
                ) { community ->
                    SearchCommunityCard(
                        community = community,
                        onClick = { onCommunityClick(community) },
                        onToggleJoin = { onToggleJoinCommunity(community) }
                    )
                }
            }

            // 3. People (explicit distinction between loading, error, unsearched, empty, and loaded counts)
            item(key = "all_people_header") {
                val peopleSubtitle = when {
                    uiState.people.isLoading -> "Searching public profiles..."
                    uiState.people.errorMessage != null -> "Search interrupted"
                    !uiState.people.hasSearched -> "Not yet searched"
                    uiState.people.items.isEmpty() -> "0 matching public profiles"
                    else -> "${uiState.people.items.size}${if (uiState.people.hasMore) "+" else ""} loaded"
                }
                SearchSectionHeader(
                    title = "People",
                    subtitle = peopleSubtitle,
                    actionLabel = if (uiState.people.items.isNotEmpty() || uiState.people.hasMore) "People Tab" else null,
                    onActionClick = if (uiState.people.items.isNotEmpty() || uiState.people.hasMore) {
                        { onSelectCategory(SearchCategory.PEOPLE) }
                    } else null,
                    actionTestTag = "search_see_all_people"
                )
            }

            when {
                uiState.people.isLoading && uiState.people.items.isEmpty() -> {
                    item(key = "all_people_loading") {
                        SearchSectionLoadingCard(
                            label = "Searching voyagers...",
                            modifier = Modifier.testTag("search_people_loading")
                        )
                    }
                }
                uiState.people.errorMessage != null && uiState.people.items.isEmpty() -> {
                    item(key = "all_people_error") {
                        SearchSectionErrorCard(
                            message = uiState.people.errorMessage,
                            onRetry = onRetryPeople,
                            testTag = "search_people_error"
                        )
                    }
                }
                uiState.people.items.isNotEmpty() -> {
                    items(
                        items = uiState.people.items.take(4),
                        key = { "all_person_${it.uid}" }
                    ) { profile ->
                        SearchPersonCard(profile = profile, onClick = { onPersonClick(profile) })
                    }
                }
            }

            // 4. Posts (honest recent-signals scope, explicitly distinguishing unsearched vs 0 matches in N scanned)
            item(key = "all_posts_header") {
                val postsSubtitle = when {
                    uiState.posts.isLoading -> "Scanning recent public posts..."
                    uiState.posts.errorMessage != null -> "Scan interrupted"
                    !uiState.posts.hasSearched -> "Not yet scanned"
                    else -> "${uiState.posts.items.size} in ${uiState.posts.scannedCount} recent scanned"
                }
                SearchSectionHeader(
                    title = "Posts",
                    subtitle = postsSubtitle,
                    actionLabel = if (uiState.posts.hasSearched) "Posts Tab" else null,
                    onActionClick = if (uiState.posts.hasSearched) {
                        { onSelectCategory(SearchCategory.POSTS) }
                    } else null,
                    actionTestTag = "search_see_all_posts"
                )
            }

            when {
                uiState.posts.isLoading && uiState.posts.items.isEmpty() -> {
                    item(key = "all_posts_loading") {
                        SearchSectionLoadingCard(
                            label = "Scanning recent public posts...",
                            modifier = Modifier.testTag("search_posts_loading")
                        )
                    }
                }
                uiState.posts.errorMessage != null && uiState.posts.items.isEmpty() -> {
                    item(key = "all_posts_error") {
                        SearchSectionErrorCard(
                            message = uiState.posts.errorMessage,
                            onRetry = onRetryPosts,
                            testTag = "search_posts_error"
                        )
                    }
                }
                uiState.posts.items.isNotEmpty() -> {
                    items(
                        items = uiState.posts.items.take(4),
                        key = { "all_post_${it.id}" }
                    ) { post ->
                        SearchPostCard(post = post, onClick = { onPostClick(post) })
                    }
                }
            }
        }

        SearchCategory.PEOPLE -> {
            item(key = "cat_people_header") {
                val subtitle = when {
                    uiState.people.isLoading -> "Searching public profiles..."
                    uiState.people.hasSearched -> "${uiState.people.items.size}${if (uiState.people.hasMore) "+" else ""} public profiles"
                    else -> "Matches public display names"
                }
                SearchSectionHeader(
                    title = "People",
                    subtitle = subtitle
                )
            }
            when {
                uiState.people.isLoading && uiState.people.items.isEmpty() -> {
                    item(key = "cat_people_loading") {
                        SearchSectionLoadingCard(
                            label = "Searching voyagers...",
                            modifier = Modifier.testTag("search_people_loading")
                        )
                    }
                }
                uiState.people.errorMessage != null && uiState.people.items.isEmpty() -> {
                    item(key = "cat_people_error") {
                        SearchSectionErrorCard(
                            message = uiState.people.errorMessage,
                            onRetry = onRetryPeople,
                            testTag = "search_people_error"
                        )
                    }
                }
                uiState.people.hasSearched && uiState.people.items.isEmpty() -> {
                    item(key = "cat_people_empty") {
                        SearchEmptyCard(
                            title = "No voyagers found",
                            subtitle = "No public profiles matched \"$cleanQuery\".",
                            testTag = "search_people_empty"
                        )
                    }
                }
                else -> {
                    items(
                        items = uiState.people.items,
                        key = { "cat_person_${it.uid}" }
                    ) { profile ->
                        SearchPersonCard(profile = profile, onClick = { onPersonClick(profile) })
                    }

                    if (uiState.people.errorMessage != null) {
                        item(key = "cat_people_more_error") {
                            SearchSectionErrorCard(
                                message = uiState.people.errorMessage,
                                onRetry = onLoadMorePeople,
                                testTag = "search_people_more_error"
                            )
                        }
                    } else if (uiState.people.isLoadingMore) {
                        item(key = "cat_people_more_loading") {
                            SearchSectionLoadingCard(label = "Loading more voyagers...")
                        }
                    } else if (uiState.people.hasMore) {
                        item(key = "cat_people_load_more") {
                            LoadMoreResultsButton(
                                label = "Load more voyagers",
                                onClick = onLoadMorePeople,
                                testTag = "search_load_more_people"
                            )
                        }
                    }
                }
            }
        }

        SearchCategory.POSTS -> {
            item(key = "cat_posts_header") {
                val scannedInfo = if (uiState.posts.scannedCount > 0) {
                    "${uiState.posts.items.size} matches in ${uiState.posts.scannedCount} recent public posts scanned"
                } else {
                    "Searches bounded recent public posts"
                }
                SearchSectionHeader(
                    title = "Posts",
                    subtitle = scannedInfo
                )
            }
            when {
                uiState.posts.isLoading && uiState.posts.items.isEmpty() -> {
                    item(key = "cat_posts_loading") {
                        SearchSectionLoadingCard(
                            label = "Scanning recent public posts...",
                            modifier = Modifier.testTag("search_posts_loading")
                        )
                    }
                }
                uiState.posts.errorMessage != null && uiState.posts.items.isEmpty() -> {
                    item(key = "cat_posts_error") {
                        SearchSectionErrorCard(
                            message = uiState.posts.errorMessage,
                            onRetry = onRetryPosts,
                            testTag = "search_posts_error"
                        )
                    }
                }
                uiState.posts.hasSearched && uiState.posts.items.isEmpty() -> {
                    item(key = "cat_posts_empty") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SearchEmptyCard(
                                title = "No matching recent posts",
                                subtitle = "No matches for \"$cleanQuery\" in the ${uiState.posts.scannedCount} most recent public posts scanned.",
                                testTag = "search_posts_empty"
                            )
                            if (uiState.posts.hasMore) {
                                LoadMoreResultsButton(
                                    label = "Scan older public posts",
                                    onClick = onLoadMorePosts,
                                    testTag = "search_load_more_posts"
                                )
                            }
                        }
                    }
                }
                else -> {
                    items(
                        items = uiState.posts.items,
                        key = { "cat_post_${it.id}" }
                    ) { post ->
                        SearchPostCard(post = post, onClick = { onPostClick(post) })
                    }

                    if (uiState.posts.errorMessage != null) {
                        item(key = "cat_posts_more_error") {
                            SearchSectionErrorCard(
                                message = uiState.posts.errorMessage,
                                onRetry = onLoadMorePosts,
                                testTag = "search_posts_more_error"
                            )
                        }
                    } else if (uiState.posts.isLoadingMore) {
                        item(key = "cat_posts_more_loading") {
                            SearchSectionLoadingCard(label = "Scanning older public posts...")
                        }
                    } else if (uiState.posts.hasMore) {
                        item(key = "cat_posts_load_more") {
                            LoadMoreResultsButton(
                                label = "Load older matching posts",
                                onClick = onLoadMorePosts,
                                testTag = "search_load_more_posts"
                            )
                        }
                    }
                }
            }
        }

        SearchCategory.COMMUNITIES -> {
            item(key = "cat_comm_header") {
                SearchSectionHeader(
                    title = "Communities",
                    subtitle = "${uiState.communities.size} found • private details require membership"
                )
            }
            if (uiState.communities.isEmpty()) {
                item(key = "cat_comm_empty") {
                    SearchEmptyCard(
                        title = "No communities found",
                        subtitle = "No public metadata matched \"$cleanQuery\". Private descriptions stay hidden unless you are a member.",
                        testTag = "search_communities_empty"
                    )
                }
            } else {
                items(
                    items = uiState.communities,
                    key = { "cat_comm_${it.id}" }
                ) { community ->
                    SearchCommunityCard(
                        community = community,
                        onClick = { onCommunityClick(community) },
                        onToggleJoin = { onToggleJoinCommunity(community) }
                    )
                }
            }
        }

        SearchCategory.MODULES -> {
            item(key = "cat_modules_header") {
                SearchSectionHeader(
                    title = "VOID Sectors",
                    subtitle = "${uiState.modules.size} matching"
                )
            }
            item(key = "cat_modules_filter") {
                ModuleAvailabilityFilterBar(
                    activeOnly = uiState.moduleStateFilter == ModuleState.AVAILABLE,
                    onToggleActiveOnly = onToggleAvailableModulesOnly
                )
            }
            if (uiState.modules.isEmpty()) {
                item(key = "cat_modules_empty") {
                    SearchEmptyCard(
                        title = "No sectors found",
                        subtitle = "No VOID modules matched \"$cleanQuery\".",
                        testTag = "search_modules_empty"
                    )
                }
            } else {
                items(
                    items = uiState.modules,
                    key = { "cat_mod_${it.id}" }
                ) { module ->
                    SearchModuleCard(module = module, onClick = { onModuleClick(module) })
                }
            }
        }
    }
}

@Composable
private fun LoadMoreResultsButton(
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalVoidColors.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .testTag(testTag),
        shape = shapes.button,
        border = BorderStroke(1.dp, colors.accentBright.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = typography.labelLarge,
            color = colors.accentBright,
            fontWeight = FontWeight.SemiBold
        )
    }
}
