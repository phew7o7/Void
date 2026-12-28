package com.example.feature.world

import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ui.components.VoidModuleTabRail
import com.example.core.ui.environment.LocalVoidEnvironment
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.LocalAnomalyManager
import com.example.core.ui.horror.interaction.hiddenAnomalyDiscovery
import com.example.core.ui.module.ModuleCategory
import com.example.core.ui.module.ModuleDetailDialog
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.module.VoidModuleRegistry
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import com.example.data.settings.ModulePreferencesState
import com.example.domain.model.Post
import com.example.feature.world.components.WorldCommunitiesDiscoverySection
import com.example.feature.world.components.WorldInterestsDialog
import com.example.feature.world.components.WorldRecentEchoesSection
import com.example.feature.world.components.WorldRecommendedSection
import com.example.feature.world.discovery.WorldDiscoveryEngine
import kotlinx.coroutines.delay

/**
 * VOID World Screen
 *
 * Exploratory discovery hub connecting users to wider VOID sectors, active communities,
 * real ecosystem activity, and personalized recommendations.
 */
@Composable
fun WorldScreen(
    modulePreferencesState: ModulePreferencesState,
    onNavigateToRoute: (String) -> Unit,
    onTogglePinModule: (String) -> Unit,
    modifier: Modifier = Modifier,
    userId: String = "default_user",
    recentPosts: List<Post> = emptyList(),
    onRecordModuleOpened: (String) -> Unit = {},
    onToggleInterest: (String) -> Unit = {},
    onTogglePersonalizeDiscovery: (Boolean) -> Unit = {},
    viewModel: WorldViewModel = viewModel(
        key = "world_$userId",
        factory = WorldViewModelFactory(userId = userId)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2800)
            viewModel.clearStatusMessage()
        }
    }

    WorldContent(
        modulePreferencesState = modulePreferencesState,
        uiState = uiState,
        recentPosts = recentPosts,
        onNavigateToRoute = onNavigateToRoute,
        onTogglePinModule = onTogglePinModule,
        onRecordModuleOpened = onRecordModuleOpened,
        onToggleInterest = onToggleInterest,
        onTogglePersonalizeDiscovery = onTogglePersonalizeDiscovery,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onSelectCategory = viewModel::selectCategory,
        onToggleOnlyAvailable = viewModel::toggleOnlyAvailable,
        onSetShowInterestsDialog = viewModel::setShowInterestsDialog,
        onToggleJoinCommunity = viewModel::toggleJoinCommunity,
        onClearFilters = viewModel::clearFilters,
        onClearStatusMessage = viewModel::clearStatusMessage,
        modifier = modifier
    )
}

@Composable
fun WorldContent(
    modulePreferencesState: ModulePreferencesState,
    uiState: WorldUiState,
    recentPosts: List<Post>,
    onNavigateToRoute: (String) -> Unit,
    onTogglePinModule: (String) -> Unit,
    onRecordModuleOpened: (String) -> Unit,
    onToggleInterest: (String) -> Unit,
    onTogglePersonalizeDiscovery: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (ModuleCategory?) -> Unit,
    onToggleOnlyAvailable: () -> Unit,
    onSetShowInterestsDialog: (Boolean) -> Unit,
    onToggleJoinCommunity: (com.example.feature.community.model.Community) -> Unit,
    onClearFilters: () -> Unit = {},
    onClearStatusMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val motion = LocalVoidMotion.current
    val environment = LocalVoidEnvironment.current

    val themeLabel = when (environment.visualTheme) {
        VisualTheme.NIGHT_FOREST -> "Night Forest"
        VisualTheme.SKY -> "Sky"
    }

    val tabRailModules = remember(modulePreferencesState) {
        modulePreferencesState.resolveTabRailModules()
    }

    val recommendations = remember(modulePreferencesState, uiState.communities) {
        WorldDiscoveryEngine.computeRecommendations(
            preferences = modulePreferencesState,
            communities = uiState.communities
        )
    }

    val filteredModules = remember(
        uiState.searchQuery,
        uiState.selectedCategory,
        uiState.onlyAvailableModules
    ) {
        uiState.filteredModules(VoidModuleRegistry.allModules)
    }

    val filteredCommunities = remember(uiState.searchQuery, uiState.communities) {
        uiState.filteredCommunities()
    }

    val activeSectorCount = remember {
        VoidModuleRegistry.allModules.count { it.state == ModuleState.AVAILABLE }
    }

    var inspectedModule by remember { mutableStateOf<VoidModule?>(null) }

    inspectedModule?.let { module ->
        ModuleDetailDialog(
            module = module,
            isPinned = modulePreferencesState.pinnedModuleIds.contains(module.id),
            onTogglePin = { onTogglePinModule(module.id) },
            onOpenModule = { m ->
                onRecordModuleOpened(m.id)
                onNavigateToRoute(m.route)
            },
            onDismiss = { inspectedModule = null }
        )
    }

    if (uiState.showInterestsDialog) {
        WorldInterestsDialog(
            selectedInterests = modulePreferencesState.selectedInterests,
            personalizeDiscovery = modulePreferencesState.personalizeDiscovery,
            onToggleInterest = onToggleInterest,
            onTogglePersonalizeDiscovery = onTogglePersonalizeDiscovery,
            onDismiss = { onSetShowInterestsDialog(false) }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("world_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VoidModuleTabRail(
            modules = tabRailModules,
            selectedModuleId = "world",
            onModuleSelected = { module ->
                if (module.state == ModuleState.AVAILABLE) {
                    onRecordModuleOpened(module.id)
                    onNavigateToRoute(module.route)
                } else {
                    inspectedModule = module
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("world_lazy_column"),
                contentPadding = PaddingValues(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.sm,
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.itemSpacing)
            ) {
                // Header: Exploratory Territory Brief
                item(key = "world_header") {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        val anomalyManager = LocalAnomalyManager.current
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "WORLD // SECTORS",
                                style = typography.labelSmall,
                                color = colors.mutedText,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✦",
                                color = colors.accentBright.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .testTag("zenith_anomaly_glyph")
                                    .hiddenAnomalyDiscovery(HorrorLevel.UNEASY) {
                                        anomalyManager?.processTrigger(HorrorTrigger.OnScreenEnter("world"))
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Explore the Void",
                            style = typography.headlineMedium,
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$themeLabel • $activeSectorCount active sectors • ${uiState.communities.size} circles",
                            style = typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }

                // Status Feedback Banner (join/leave community confirmation)
                item(key = "world_status_banner") {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !uiState.statusMessage.isNullOrBlank(),
                        enter = fadeIn(motion.fadeSpec()) + expandVertically(motion.finiteSpatialSpec()),
                        exit = fadeOut(motion.fadeSpec()) + shrinkVertically(motion.finiteSpatialSpec())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shapes.cornerMedium)
                                .background(colors.accentContainer)
                                .border(borders.accent, shapes.cornerMedium)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("world_status_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.statusMessage.orEmpty(),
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
                                    contentDescription = "Dismiss status message",
                                    tint = colors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Search & Filter Controls
                item(key = "world_search_filter") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = "Search sectors, communities, interests...",
                                    style = typography.bodySmall,
                                    color = colors.mutedText
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = colors.secondaryText
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = colors.secondaryText
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = shapes.inputField,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.primaryText,
                                unfocusedTextColor = colors.primaryText,
                                focusedBorderColor = colors.accentBright,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedContainerColor = colors.glassSurface.copy(alpha = 0.55f),
                                unfocusedContainerColor = colors.glassSurface.copy(alpha = 0.40f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("world_search_input")
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item(key = "filter_all_categories") {
                                val selected = uiState.selectedCategory == null && !uiState.onlyAvailableModules
                                FilterChip(
                                    selected = selected,
                                    onClick = onClearFilters,
                                    label = { Text("All", style = typography.labelLarge) },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = colors.borderSubtle,
                                        selectedBorderColor = colors.accentBright
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accentContainer,
                                        selectedLabelColor = colors.primaryText,
                                        labelColor = colors.secondaryText
                                    ),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("world_filter_all")
                                )
                            }
                            item(key = "filter_active_only") {
                                FilterChip(
                                    selected = uiState.onlyAvailableModules,
                                    onClick = onToggleOnlyAvailable,
                                    label = { Text("Active Only", style = typography.labelLarge) },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = uiState.onlyAvailableModules,
                                        borderColor = colors.borderSubtle,
                                        selectedBorderColor = colors.accentBright
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accentContainer,
                                        selectedLabelColor = colors.primaryText,
                                        labelColor = colors.secondaryText
                                    ),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("world_filter_active_only")
                                )
                            }
                            items(
                                items = ModuleCategory.entries,
                                key = { "cat_${it.name}" }
                            ) { category ->
                                val selected = uiState.selectedCategory == category
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectCategory(category) },
                                    label = { Text(category.displayName, style = typography.labelLarge) },
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = colors.borderSubtle,
                                        selectedBorderColor = colors.accentBright
                                    ),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.accentContainer,
                                        selectedLabelColor = colors.primaryText,
                                        labelColor = colors.secondaryText
                                    ),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("world_category_${category.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Personalized / Spotlight Recommendations (when not actively filtering)
                if (uiState.searchQuery.isBlank() && uiState.selectedCategory == null) {
                    item(key = "world_recommended") {
                        WorldRecommendedSection(
                            recommendations = recommendations,
                            onModuleClick = { module ->
                                if (module.state == ModuleState.AVAILABLE) {
                                    onRecordModuleOpened(module.id)
                                    onNavigateToRoute(module.route)
                                } else {
                                    inspectedModule = module
                                }
                            },
                            onOpenInterestsDialog = { onSetShowInterestsDialog(true) }
                        )
                    }
                }

                // Real Ecosystem Communities Discovery
                if (filteredCommunities.isNotEmpty() && uiState.selectedCategory == null) {
                    item(key = "world_communities") {
                        WorldCommunitiesDiscoverySection(
                            communities = if (uiState.searchQuery.isBlank()) {
                                recommendations.recommendedCommunities
                            } else {
                                filteredCommunities
                            },
                            onCommunityClick = { communityId ->
                                onRecordModuleOpened(VoidModuleRegistry.COMMUNITIES.id)
                                onNavigateToRoute("community/$communityId")
                            },
                            onToggleJoin = onToggleJoinCommunity,
                            onExploreAllCommunities = {
                                onRecordModuleOpened(VoidModuleRegistry.COMMUNITIES.id)
                                onNavigateToRoute("communities")
                            }
                        )
                    }
                }

                // Real Recent Ecosystem Signals (only when real posts exist)
                if (recentPosts.isNotEmpty() && uiState.searchQuery.isBlank() && uiState.selectedCategory == null) {
                    item(key = "world_recent_echoes") {
                        WorldRecentEchoesSection(
                            posts = recentPosts,
                            onPostClick = { post -> onNavigateToRoute("comments/${post.id}") },
                            onOpenFeed = {
                                onRecordModuleOpened(VoidModuleRegistry.FEED.id)
                                onNavigateToRoute("feed")
                            }
                        )
                    }
                }

                // Grouped Thematic Territories
                val grouped = ModuleCategory.entries.mapNotNull { category ->
                    val list = filteredModules.filter { it.category == category }
                    if (list.isEmpty()) null else category to list
                }

                if (grouped.isEmpty()) {
                    item(key = "world_empty_modules") {
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("world_empty_state"),
                            shape = shapes.card,
                            border = borders.subtle
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.lg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "No matching sectors found",
                                    style = typography.titleMedium,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = "Try adjusting your search query or category filters to explore all VOID territories.",
                                    style = typography.bodySmall,
                                    color = colors.secondaryText
                                )
                                Button(
                                    onClick = onClearFilters,
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("world_clear_filters_button"),
                                    shape = shapes.button,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentBright,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text("Clear Filters", style = typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    grouped.forEach { (category, modulesInCategory) ->
                        item(key = "territory_${category.name}") {
                            SectorTerritoryContainer(
                                category = category,
                                modules = modulesInCategory,
                                pinnedModuleIds = modulePreferencesState.pinnedModuleIds,
                                onModuleClick = { module ->
                                    if (module.state == ModuleState.AVAILABLE) {
                                        onRecordModuleOpened(module.id)
                                        onNavigateToRoute(module.route)
                                    } else {
                                        inspectedModule = module
                                    }
                                },
                                onInspectModule = { module -> inspectedModule = module },
                                onTogglePin = onTogglePinModule
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectorTerritoryContainer(
    category: ModuleCategory,
    modules: List<VoidModule>,
    pinnedModuleIds: Set<String>,
    onModuleClick: (VoidModule) -> Unit,
    onInspectModule: (VoidModule) -> Unit,
    onTogglePin: (String) -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.cardContentPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.cardContentPadding, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.accentBright)
                    )
                    Text(
                        text = category.displayName.uppercase(),
                        style = typography.labelSmall,
                        color = colors.mutedText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
                Text(
                    text = "${modules.size} sectors",
                    style = typography.labelSmall,
                    color = colors.mutedText
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            modules.forEachIndexed { index, module ->
                val isPinned = pinnedModuleIds.contains(module.id)

                SectorItemRow(
                    module = module,
                    isPinned = isPinned,
                    onClick = { onModuleClick(module) },
                    onInspect = { onInspectModule(module) },
                    onTogglePin = { onTogglePin(module.id) }
                )

                if (index < modules.size - 1) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = spacing.cardContentPadding),
                        thickness = 0.5.dp,
                        color = colors.borderSubtle.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectorItemRow(
    module: VoidModule,
    isPinned: Boolean,
    onClick: () -> Unit,
    onInspect: () -> Unit,
    onTogglePin: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val isAvailable = module.state == ModuleState.AVAILABLE
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.primaryText),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("sector_tile_${module.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isAvailable) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.65f))
                .border(if (isAvailable) borders.accent else borders.subtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = module.icon,
                contentDescription = null,
                tint = if (isAvailable) colors.accentBright else colors.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = module.displayName,
                    style = typography.titleSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .clip(shapes.cornerExtraSmall)
                        .background(if (isAvailable) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = module.state.badgeLabel,
                        style = typography.labelSmall,
                        fontSize = 8.5.sp,
                        color = if (isAvailable) colors.accentBright else colors.mutedText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = module.description,
                style = typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = onInspect,
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = "Inspect ${module.displayName} details"
                }
                .testTag("module_detail_${module.id}")
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }

        IconButton(
            onClick = onTogglePin,
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = if (isPinned) "Unpin ${module.displayName}" else "Pin ${module.displayName}"
                }
                .testTag("pin_action_${module.id}")
        ) {
            Icon(
                imageVector = if (isPinned) Icons.Default.Check else Icons.Default.Star,
                contentDescription = null,
                tint = if (isPinned) colors.accentBright else colors.mutedText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
