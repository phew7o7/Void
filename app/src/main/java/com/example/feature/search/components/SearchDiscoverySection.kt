package com.example.feature.search.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import com.example.data.settings.ModulePreferencesState
import com.example.domain.model.Post
import com.example.domain.model.PublicProfile
import com.example.feature.community.model.Community
import com.example.feature.search.SearchCategory
import com.example.feature.search.SearchUiState
import com.example.feature.world.discovery.WorldDiscoveryRecommendations

/**
 * Renders the empty-query Discovery Home sections inside the search LazyColumn.
 * Uses only real application data (local recent searches, World recommendations,
 * real public profiles, real communities, and recent feed signals).
 */
fun LazyListScope.searchDiscoveryHomeItems(
    uiState: SearchUiState,
    recommendations: WorldDiscoveryRecommendations,
    modulePreferencesState: ModulePreferencesState,
    recentFeedPosts: List<Post>,
    onSelectRecentQuery: (String) -> Unit,
    onRemoveRecentQuery: (String) -> Unit,
    onRequestClearHistory: () -> Unit,
    onToggleSaveHistory: (Boolean) -> Unit,
    onTogglePersonalizeDiscovery: (Boolean) -> Unit,
    onSelectCategory: (SearchCategory) -> Unit,
    onToggleAvailableModulesOnly: () -> Unit,
    onModuleClick: (VoidModule) -> Unit,
    onCommunityClick: (Community) -> Unit,
    onToggleJoinCommunity: (Community) -> Unit,
    onPersonClick: (PublicProfile) -> Unit,
    onPostClick: (Post) -> Unit,
    onRetrySuggestions: () -> Unit
) {
    // 1. Recent Searches & Local History Controls
    if (uiState.selectedCategory == SearchCategory.ALL || uiState.recentQueries.isNotEmpty() || !uiState.saveHistoryEnabled) {
        item(key = "discovery_recent_searches") {
            RecentSearchHistorySection(
                recentQueries = uiState.recentQueries,
                saveHistoryEnabled = uiState.saveHistoryEnabled,
                onSelectQuery = onSelectRecentQuery,
                onRemoveQuery = onRemoveRecentQuery,
                onRequestClearHistory = onRequestClearHistory,
                onToggleSaveEnabled = onToggleSaveHistory
            )
        }
    }

    // 2. Discovery Context & Personalization Opt-out Banner
    if (uiState.selectedCategory == SearchCategory.ALL) {
        item(key = "discovery_personalization_banner") {
            val clearSourceText = if (modulePreferencesState.personalizeDiscovery) {
                recommendations.basisLabel
            } else {
                "Non-personalized directory: active sectors, public communities, and profiles"
            }
            DiscoveryPersonalizationBanner(
                basisLabel = clearSourceText,
                isPersonalized = modulePreferencesState.personalizeDiscovery,
                onTogglePersonalize = onTogglePersonalizeDiscovery
            )
        }
    }

    // 3. Recommended / Filtered Modules
    if (uiState.selectedCategory == SearchCategory.ALL || uiState.selectedCategory == SearchCategory.MODULES) {
        val displayModules = if (uiState.selectedCategory == SearchCategory.MODULES) {
            uiState.modules
        } else {
            recommendations.recommendedModules.take(3)
        }

        item(key = "discovery_modules_header") {
            SearchSectionHeader(
                title = when {
                    uiState.selectedCategory == SearchCategory.MODULES -> "VOID Sectors"
                    modulePreferencesState.personalizeDiscovery -> "Recommended Sectors"
                    else -> "Available Sectors"
                },
                subtitle = when {
                    uiState.selectedCategory == SearchCategory.MODULES -> "${displayModules.size} sectors in ecosystem"
                    modulePreferencesState.personalizeDiscovery -> recommendations.basisLabel
                    else -> "Active non-personalized ecosystem destinations"
                },
                actionLabel = if (uiState.selectedCategory == SearchCategory.ALL) "Explore All" else null,
                onActionClick = if (uiState.selectedCategory == SearchCategory.ALL) {
                    { onSelectCategory(SearchCategory.MODULES) }
                } else null,
                actionTestTag = "search_discovery_see_all_modules"
            )
        }

        if (uiState.selectedCategory == SearchCategory.MODULES) {
            item(key = "discovery_modules_filter") {
                ModuleAvailabilityFilterBar(
                    activeOnly = uiState.moduleStateFilter == ModuleState.AVAILABLE,
                    onToggleActiveOnly = onToggleAvailableModulesOnly
                )
            }
        }

        items(
            items = displayModules,
            key = { "disc_mod_${it.id}" }
        ) { module ->
            SearchModuleCard(
                module = module,
                onClick = { onModuleClick(module) }
            )
        }
    }

    // 4. Communities Spotlight
    if (uiState.selectedCategory == SearchCategory.ALL || uiState.selectedCategory == SearchCategory.COMMUNITIES) {
        val displayCommunities = if (uiState.selectedCategory == SearchCategory.COMMUNITIES) {
            uiState.allKnownCommunities
        } else {
            recommendations.recommendedCommunities.ifEmpty { uiState.allKnownCommunities.take(2) }
        }

        if (displayCommunities.isNotEmpty()) {
            item(key = "discovery_communities_header") {
                SearchSectionHeader(
                    title = if (uiState.selectedCategory == SearchCategory.COMMUNITIES) "Communities" else "Discover Communities",
                    subtitle = if (modulePreferencesState.personalizeDiscovery) {
                        "Public enclaves & circles matching your activity"
                    } else {
                        "Directory of public & private VOID communities"
                    },
                    actionLabel = if (uiState.selectedCategory == SearchCategory.ALL) "See All" else null,
                    onActionClick = if (uiState.selectedCategory == SearchCategory.ALL) {
                        { onSelectCategory(SearchCategory.COMMUNITIES) }
                    } else null,
                    actionTestTag = "search_discovery_see_all_communities"
                )
            }

            items(
                items = displayCommunities,
                key = { "disc_comm_${it.id}" }
            ) { community ->
                SearchCommunityCard(
                    community = community,
                    onClick = { onCommunityClick(community) },
                    onToggleJoin = { onToggleJoinCommunity(community) }
                )
            }
        }
    }

    // 5. Suggested Voyagers (from real publicProfiles)
    if (uiState.selectedCategory == SearchCategory.ALL || uiState.selectedCategory == SearchCategory.PEOPLE) {
        item(key = "discovery_people_header") {
            SearchSectionHeader(
                title = "Voyagers in VOID",
                subtitle = "Active public profiles from directory",
                actionLabel = if (uiState.selectedCategory == SearchCategory.ALL && uiState.suggestedProfiles.isNotEmpty()) "Browse" else null,
                onActionClick = if (uiState.selectedCategory == SearchCategory.ALL && uiState.suggestedProfiles.isNotEmpty()) {
                    { onSelectCategory(SearchCategory.PEOPLE) }
                } else null,
                actionTestTag = "search_discovery_see_all_people"
            )
        }

        when {
            uiState.isLoadingSuggestions -> {
                item(key = "discovery_people_loading") {
                    SearchSectionLoadingCard(label = "Loading public profiles...")
                }
            }
            uiState.suggestionsError != null -> {
                item(key = "discovery_people_error") {
                    SearchSectionErrorCard(
                        message = uiState.suggestionsError,
                        onRetry = onRetrySuggestions,
                        testTag = "search_suggestions_error"
                    )
                }
            }
            uiState.suggestedProfiles.isEmpty() -> {
                item(key = "discovery_people_empty") {
                    SearchEmptyCard(
                        title = "Type a name to find Voyagers",
                        subtitle = "Search matches public display names across VOID.",
                        testTag = "search_suggestions_empty"
                    )
                }
            }
            else -> {
                val list = if (uiState.selectedCategory == SearchCategory.ALL) {
                    uiState.suggestedProfiles.take(3)
                } else {
                    uiState.suggestedProfiles
                }
                items(
                    items = list,
                    key = { "disc_person_${it.uid}" }
                ) { profile ->
                    SearchPersonCard(
                        profile = profile,
                        onClick = { onPersonClick(profile) }
                    )
                }
            }
        }
    }

    // 6. Recent Public Signals (only if real posts already loaded in feed)
    if (uiState.selectedCategory == SearchCategory.ALL || uiState.selectedCategory == SearchCategory.POSTS) {
        if (recentFeedPosts.isNotEmpty()) {
            val previewPosts = if (uiState.selectedCategory == SearchCategory.POSTS) {
                recentFeedPosts.take(10)
            } else {
                recentFeedPosts.take(3)
            }

            item(key = "discovery_posts_header") {
                SearchSectionHeader(
                    title = "Recent Public Posts",
                    subtitle = "Latest loaded entries from the public feed",
                    actionLabel = if (uiState.selectedCategory == SearchCategory.ALL) "Posts Tab" else null,
                    onActionClick = if (uiState.selectedCategory == SearchCategory.ALL) {
                        { onSelectCategory(SearchCategory.POSTS) }
                    } else null,
                    actionTestTag = "search_discovery_see_all_posts"
                )
            }

            items(
                items = previewPosts,
                key = { "disc_post_${it.id}" }
            ) { post ->
                SearchPostCard(
                    post = post,
                    onClick = { onPostClick(post) }
                )
            }
        } else if (uiState.selectedCategory == SearchCategory.POSTS) {
            item(key = "discovery_posts_prompt") {
                SearchEmptyCard(
                    title = "Search Recent Public Posts",
                    subtitle = "Enter keywords or an author display name to filter bounded recent public posts.",
                    testTag = "search_posts_discovery_prompt"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecentSearchHistorySection(
    recentQueries: List<String>,
    saveHistoryEnabled: Boolean,
    onSelectQuery: (String) -> Unit,
    onRemoveQuery: (String) -> Unit,
    onRequestClearHistory: () -> Unit,
    onToggleSaveEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_recent_history_card"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Recent Searches",
                        style = typography.titleSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleSaveEnabled(!saveHistoryEnabled) },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("search_toggle_history_saving")
                    ) {
                        Icon(
                            imageVector = if (saveHistoryEnabled) Icons.Default.PauseCircleOutline else Icons.Default.PlayCircleOutline,
                            contentDescription = if (saveHistoryEnabled) "Pause search history" else "Resume search history",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (recentQueries.isNotEmpty()) {
                        TextButton(
                            onClick = onRequestClearHistory,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("search_clear_history")
                        ) {
                            Text(
                                text = "Clear",
                                style = typography.labelLarge,
                                color = colors.accentBright,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (!saveHistoryEnabled) {
                Text(
                    text = "Local search history is paused. Queries are not saved on this device.",
                    style = typography.bodySmall,
                    color = colors.mutedText,
                    modifier = Modifier.testTag("search_history_paused_note")
                )
            } else if (recentQueries.isEmpty()) {
                Text(
                    text = "No recent searches yet. Queries you submit stay private on this device.",
                    style = typography.bodySmall,
                    color = colors.mutedText,
                    modifier = Modifier.testTag("search_history_empty_note")
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentQueries.forEachIndexed { index, query ->
                        RecentQueryChip(
                            query = query,
                            index = index,
                            onSelect = { onSelectQuery(query) },
                            onRemove = { onRemoveQuery(query) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentQueryChip(
    query: String,
    index: Int,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    Row(
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .clip(shapes.chip)
            .background(colors.elevatedSurface.copy(alpha = 0.7f))
            .border(borders.subtle, shapes.chip),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .sizeIn(minHeight = 48.dp)
                .clickable(role = Role.Button, onClick = onSelect)
                .semantics { contentDescription = "Search again for $query" }
                .testTag("search_recent_chip_$index")
                .padding(start = 14.dp, end = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = query,
                style = typography.labelLarge,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("search_remove_recent_$index")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $query from recent searches",
                tint = colors.mutedText,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun ClearSearchHistoryDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    Dialog(onDismissRequest = onDismiss) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("search_clear_history_dialog"),
            shape = shapes.dialog,
            border = borders.standard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Clear Search History?",
                    style = typography.titleMedium,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "This removes your saved search queries from this device. Nothing is uploaded or shared.",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("search_clear_history_cancel"),
                        shape = shapes.button,
                        border = borders.subtle
                    ) {
                        Text(
                            text = "Cancel",
                            style = typography.labelLarge,
                            color = colors.primaryText
                        )
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("search_clear_history_confirm"),
                        shape = shapes.button,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBright,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Clear All",
                            style = typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiscoveryPersonalizationBanner(
    basisLabel: String,
    isPersonalized: Boolean,
    onTogglePersonalize: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_personalization_banner"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.cardContentPadding, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = if (isPersonalized) colors.accentBright else colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPersonalized) "Personalized Discovery" else "Standard Discovery",
                    style = typography.labelLarge,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = basisLabel,
                    style = typography.bodySmall,
                    color = colors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = isPersonalized,
                onCheckedChange = onTogglePersonalize,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("search_personalize_toggle"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.primaryText,
                    checkedTrackColor = colors.accentContainer,
                    checkedBorderColor = colors.accentBright
                )
            )
        }
    }
}

@Composable
fun ModuleAvailabilityFilterBar(
    activeOnly: Boolean,
    onToggleActiveOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onToggleActiveOnly,
            modifier = Modifier
                .sizeIn(minHeight = 48.dp)
                .testTag("search_modules_available_filter"),
            shape = shapes.buttonCompact,
            border = BorderStroke(
                1.dp,
                if (activeOnly) colors.accentBright else colors.borderSubtle
            )
        ) {
            Text(
                text = if (activeOnly) "Active Sectors Only: ON" else "Filter: Active Sectors Only",
                style = typography.labelLarge,
                color = if (activeOnly) colors.accentBright else colors.secondaryText,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
    }
}
