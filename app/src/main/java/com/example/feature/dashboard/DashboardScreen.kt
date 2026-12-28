package com.example.feature.dashboard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.ui.components.VoidModuleTabRail
import com.example.core.ui.environment.LocalVoidEnvironment
import com.example.core.ui.environment.VisualTheme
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
import com.example.data.settings.PrimaryEntryPoint
import com.example.domain.model.Notification
import com.example.domain.model.Post
import com.example.domain.model.User
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType
import com.example.feature.dashboard.widgets.AddWidgetDialog
import com.example.feature.dashboard.widgets.DashboardEditableWidgetWrapper
import com.example.feature.dashboard.widgets.EntryPointSelectorWidgetCard
import com.example.feature.dashboard.widgets.JoinedCommunitiesWidgetCard
import com.example.feature.dashboard.widgets.LatestPostsWidgetCard
import com.example.feature.dashboard.widgets.NotificationsOverviewWidgetCard
import com.example.feature.dashboard.widgets.PersonalPresenceWidgetCard
import com.example.feature.dashboard.widgets.PinnedModulesWidgetCard
import com.example.feature.dashboard.widgets.RecentConversationsWidgetCard
import com.example.feature.dashboard.widgets.RestoreDefaultLayoutDialog
import com.example.feature.dashboard.widgets.WidgetConfigDialog
import com.example.feature.dashboard.widgets.WorldTelemetryWidgetCard
import kotlinx.coroutines.delay

/**
 * VOID Dashboard Screen
 *
 * Personal, modular command environment organized around the user's real
 * activity, communities, conversations, alerts, and preferred VOID modules.
 */
@Composable
fun DashboardScreen(
    user: User,
    latestPost: Post?,
    unreadNotificationsCount: Int,
    modulePreferencesState: ModulePreferencesState,
    onNavigateToRoute: (String) -> Unit,
    onTogglePinModule: (String) -> Unit,
    onSelectPrimaryEntryPoint: (PrimaryEntryPoint) -> Unit,
    modifier: Modifier = Modifier,
    recentPosts: List<Post> = listOfNotNull(latestPost),
    recentNotifications: List<Notification> = emptyList(),
    onRecordModuleOpened: (String) -> Unit = {},
    viewModel: DashboardViewModel = viewModel(
        key = "dashboard_${user.uid}",
        factory = DashboardViewModelFactory(userId = user.uid, context = LocalContext.current)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2800)
            viewModel.clearStatusMessage()
        }
    }

    DashboardContent(
        user = user,
        recentPosts = recentPosts.ifEmpty { listOfNotNull(latestPost) },
        unreadNotificationsCount = unreadNotificationsCount,
        recentNotifications = recentNotifications,
        modulePreferencesState = modulePreferencesState,
        uiState = uiState,
        onNavigateToRoute = onNavigateToRoute,
        onTogglePinModule = onTogglePinModule,
        onSelectPrimaryEntryPoint = onSelectPrimaryEntryPoint,
        onRecordModuleOpened = onRecordModuleOpened,
        onEnterEditMode = viewModel::enterEditMode,
        onCancelEditing = viewModel::cancelEditing,
        onSaveEditing = viewModel::saveEditing,
        onShowAddWidgetSheet = viewModel::showAddWidgetSheet,
        onAddWidget = viewModel::addWidget,
        onRemoveWidget = viewModel::removeWidget,
        onToggleWidgetVisibility = viewModel::toggleWidgetVisibility,
        onMoveWidgetUp = viewModel::moveWidgetUp,
        onMoveWidgetDown = viewModel::moveWidgetDown,
        onUpdateWidgetSizeAndConfig = viewModel::updateWidgetSizeAndConfig,
        onOpenWidgetConfig = viewModel::openWidgetConfig,
        onPromptRestoreDefault = viewModel::promptRestoreDefault,
        onRestoreDefault = viewModel::restoreDefaultLayout,
        onClearStatusMessage = viewModel::clearStatusMessage,
        modifier = modifier
    )
}

@Composable
fun DashboardContent(
    user: User,
    recentPosts: List<Post>,
    unreadNotificationsCount: Int,
    recentNotifications: List<Notification>,
    modulePreferencesState: ModulePreferencesState,
    uiState: DashboardUiState,
    onNavigateToRoute: (String) -> Unit,
    onTogglePinModule: (String) -> Unit,
    onSelectPrimaryEntryPoint: (PrimaryEntryPoint) -> Unit,
    onRecordModuleOpened: (String) -> Unit,
    onEnterEditMode: () -> Unit,
    onCancelEditing: () -> Unit,
    onSaveEditing: () -> Unit,
    onShowAddWidgetSheet: (Boolean) -> Unit,
    onAddWidget: (DashboardWidgetType) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onToggleWidgetVisibility: (String) -> Unit,
    onMoveWidgetUp: (String) -> Unit,
    onMoveWidgetDown: (String) -> Unit,
    onResizeWidget: (String, DashboardWidgetSize) -> Unit = { _, _ -> },
    onUpdateWidgetConfig: (String, DashboardWidgetConfig) -> Unit = { _, _ -> },
    onUpdateWidgetSizeAndConfig: ((String, DashboardWidgetSize, DashboardWidgetConfig) -> Unit)? = null,
    onOpenWidgetConfig: (String?) -> Unit,
    onPromptRestoreDefault: (Boolean) -> Unit,
    onRestoreDefault: () -> Unit,
    onClearStatusMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val motion = LocalVoidMotion.current

    val tabRailModules = remember(modulePreferencesState) {
        modulePreferencesState.resolveTabRailModules()
    }

    var inspectedModule by remember { mutableStateOf<VoidModule?>(null) }

    // Cancel edit mode cleanly on system Back gesture
    BackHandler(enabled = uiState.isEditing) {
        onCancelEditing()
    }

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

    if (uiState.showAddWidgetSheet) {
        AddWidgetDialog(
            availableWidgets = uiState.availableWidgetDefinitionsToAdd(),
            placedWidgets = uiState.placedWidgetDefinitions(),
            onAddWidget = onAddWidget,
            onDismiss = { onShowAddWidgetSheet(false) }
        )
    }

    uiState.configuringWidgetId?.let { widgetId ->
        val instance = uiState.activeLayout.widgets.firstOrNull { it.instanceId == widgetId }
        if (instance != null) {
            WidgetConfigDialog(
                instance = instance,
                onApply = { newSize, cfg ->
                    if (onUpdateWidgetSizeAndConfig != null) {
                        onUpdateWidgetSizeAndConfig(instance.instanceId, newSize, cfg)
                    } else {
                        onResizeWidget(instance.instanceId, newSize)
                        onUpdateWidgetConfig(instance.instanceId, cfg)
                    }
                },
                onDismiss = { onOpenWidgetConfig(null) }
            )
        }
    }

    if (uiState.showRestoreDefaultConfirmation) {
        RestoreDefaultLayoutDialog(
            onConfirm = onRestoreDefault,
            onDismiss = { onPromptRestoreDefault(false) }
        )
    }

    val activeWidgets = if (uiState.isEditing) {
        uiState.activeLayout.normalized().widgets
    } else {
        uiState.activeLayout.visibleWidgets()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("dashboard_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VoidModuleTabRail(
            modules = tabRailModules,
            selectedModuleId = "dashboard",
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
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.sm,
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.itemSpacing)
            ) {
                item(key = "dashboard_header") {
                    DashboardHeader(
                        user = user,
                        unreadNotificationsCount = unreadNotificationsCount,
                        isEditing = uiState.isEditing,
                        onNavigateToProfile = { onNavigateToRoute("profile") },
                        onNavigateToNotifications = { onNavigateToRoute("notifications") },
                        onToggleEditMode = {
                            if (uiState.isEditing) onCancelEditing() else onEnterEditMode()
                        }
                    )
                }

                item(key = "dashboard_status_banner") {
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
                                .testTag("dashboard_status_banner"),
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

                item(key = "dashboard_edit_bar") {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isEditing,
                        enter = fadeIn(motion.fadeSpec()) + expandVertically(motion.finiteSpatialSpec()),
                        exit = fadeOut(motion.fadeSpec()) + shrinkVertically(motion.finiteSpatialSpec())
                    ) {
                        DashboardEditToolbar(
                            hasUnsavedChanges = uiState.hasUnsavedChanges,
                            visibleCount = uiState.activeLayout.widgets.count { it.isVisible },
                            totalCount = uiState.activeLayout.widgets.size,
                            onAddWidget = { onShowAddWidgetSheet(true) },
                            onRestoreDefault = { onPromptRestoreDefault(true) },
                            onCancel = onCancelEditing,
                            onSave = onSaveEditing
                        )
                    }
                }

                if (uiState.isLoadingLayout && activeWidgets.isEmpty()) {
                    item(key = "dashboard_loading") {
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = shapes.card,
                            border = borders.subtle
                        ) {
                            Text(
                                text = "Synchronizing your personal workspace...",
                                style = typography.bodyMedium,
                                color = colors.secondaryText,
                                modifier = Modifier.padding(spacing.lg)
                            )
                        }
                    }
                } else if (activeWidgets.isEmpty()) {
                    item(key = "dashboard_empty_widgets") {
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_empty_state"),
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
                                    text = "Your Dashboard is currently clear.",
                                    style = typography.titleMedium,
                                    color = colors.primaryText
                                )
                                Text(
                                    text = "Add modules or restore the default layout to organize your VOID workspace.",
                                    style = typography.bodySmall,
                                    color = colors.secondaryText
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onPromptRestoreDefault(true) },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                                        shape = shapes.button
                                    ) {
                                        Text("Restore Default", color = colors.primaryText)
                                    }
                                    Button(
                                        onClick = {
                                            onEnterEditMode()
                                            onShowAddWidgetSheet(true)
                                        },
                                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                                        shape = shapes.button,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentBright,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text("Add Widget")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = activeWidgets,
                        key = { _, item -> item.instanceId }
                    ) { index, instance ->
                        val itemModifier = Modifier.animateItem(
                            fadeInSpec = motion.fadeSpec(),
                            fadeOutSpec = motion.fadeSpec(),
                            placementSpec = motion.finiteSpatialSpec()
                        )
                        val widgetContent: @Composable () -> Unit = {
                            DashboardWidgetRenderer(
                                instance = instance,
                                user = user,
                                tabRailModules = tabRailModules,
                                recentPosts = recentPosts,
                                unreadNotificationsCount = unreadNotificationsCount,
                                recentNotifications = recentNotifications,
                                uiState = uiState,
                                currentEntryPoint = modulePreferencesState.primaryEntryPoint,
                                onNavigateToRoute = onNavigateToRoute,
                                onRecordModuleOpened = onRecordModuleOpened,
                                onInspectModule = { inspectedModule = it },
                                onSelectPrimaryEntryPoint = onSelectPrimaryEntryPoint
                            )
                        }

                        Box(modifier = itemModifier.fillMaxWidth()) {
                            if (uiState.isEditing) {
                                DashboardEditableWidgetWrapper(
                                    instance = instance,
                                    isFirst = index == 0,
                                    isLast = index == activeWidgets.lastIndex,
                                    onMoveUp = { onMoveWidgetUp(instance.instanceId) },
                                    onMoveDown = { onMoveWidgetDown(instance.instanceId) },
                                    onToggleVisibility = { onToggleWidgetVisibility(instance.instanceId) },
                                    onConfigure = { onOpenWidgetConfig(instance.instanceId) },
                                    onRemove = { onRemoveWidget(instance.instanceId) },
                                    content = widgetContent
                                )
                            } else {
                                widgetContent()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardWidgetRenderer(
    instance: DashboardWidgetInstance,
    user: User,
    tabRailModules: List<VoidModule>,
    recentPosts: List<Post>,
    unreadNotificationsCount: Int,
    recentNotifications: List<Notification>,
    uiState: DashboardUiState,
    currentEntryPoint: PrimaryEntryPoint,
    onNavigateToRoute: (String) -> Unit,
    onRecordModuleOpened: (String) -> Unit,
    onInspectModule: (VoidModule) -> Unit,
    onSelectPrimaryEntryPoint: (PrimaryEntryPoint) -> Unit
) {
    when (instance.type) {
        DashboardWidgetType.PINNED_MODULES -> PinnedModulesWidgetCard(
            instance = instance,
            pinnedModules = tabRailModules,
            onModuleClick = { module ->
                if (module.state == ModuleState.AVAILABLE) {
                    onRecordModuleOpened(module.id)
                    onNavigateToRoute(module.route)
                } else {
                    onInspectModule(module)
                }
            },
            onManageInWorld = { onNavigateToRoute("world") }
        )

        DashboardWidgetType.LATEST_POSTS -> LatestPostsWidgetCard(
            instance = instance,
            posts = recentPosts,
            onOpenFeed = { onNavigateToRoute("feed") },
            onOpenPost = { post -> onNavigateToRoute("comments/${post.id}") }
        )

        DashboardWidgetType.JOINED_COMMUNITIES -> JoinedCommunitiesWidgetCard(
            instance = instance,
            joinedCommunities = uiState.joinedCommunities,
            suggestedCommunities = uiState.suggestedCommunities,
            onCommunityClick = { communityId -> onNavigateToRoute("community/$communityId") },
            onOpenCommunitiesHub = { onNavigateToRoute("communities") }
        )

        DashboardWidgetType.NOTIFICATIONS_OVERVIEW -> NotificationsOverviewWidgetCard(
            instance = instance,
            unreadCount = unreadNotificationsCount,
            notifications = recentNotifications,
            onOpenNotifications = { onNavigateToRoute("notifications") }
        )

        DashboardWidgetType.RECENT_CONVERSATIONS -> RecentConversationsWidgetCard(
            instance = instance,
            currentUserId = user.uid,
            conversations = uiState.recentConversations,
            onOpenConversations = { onNavigateToRoute("conversations") },
            onOpenConversation = { conv ->
                val otherId = conv.getOtherParticipantId(user.uid)
                if (otherId != null) {
                    onNavigateToRoute("chat/${conv.id}?otherUserId=$otherId")
                } else {
                    onNavigateToRoute("chat/${conv.id}")
                }
            }
        )

        DashboardWidgetType.ENTRY_POINT_SELECTOR -> EntryPointSelectorWidgetCard(
            instance = instance,
            currentEntryPoint = currentEntryPoint,
            onSelectEntryPoint = onSelectPrimaryEntryPoint
        )

        DashboardWidgetType.WORLD_EXPLORER_OVERVIEW -> WorldTelemetryWidgetCard(
            instance = instance,
            onExploreWorld = { onNavigateToRoute("world") }
        )

        DashboardWidgetType.PERSONAL_PRESENCE -> PersonalPresenceWidgetCard(
            instance = instance,
            user = user,
            onOpenCharacterStudio = { onNavigateToRoute("character_editor") },
            onOpenCustomizationStudio = { onNavigateToRoute("customization_studio") }
        )
    }
}

@Composable
private fun DashboardHeader(
    user: User,
    unreadNotificationsCount: Int,
    isEditing: Boolean,
    onNavigateToProfile: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onToggleEditMode: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val environment = LocalVoidEnvironment.current

    val themeLabel = when (environment.visualTheme) {
        VisualTheme.NIGHT_FOREST -> "Night Forest"
        VisualTheme.SKY -> "Sky"
    }

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accentContainer)
                    .border(borders.accent, CircleShape)
                    .clickable(onClick = onNavigateToProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (user.displayName.firstOrNull() ?: 'V').uppercase(),
                    style = typography.titleLarge,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MY VOID // DASHBOARD",
                    style = typography.labelSmall,
                    color = colors.mutedText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = user.displayName.ifBlank { "Voyager" },
                    style = typography.headlineSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$themeLabel • Personal Workspace",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            IconButton(
                onClick = onToggleEditMode,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("dashboard_edit_button")
            ) {
                Icon(
                    imageVector = if (isEditing) Icons.Default.Close else Icons.Default.Edit,
                    contentDescription = if (isEditing) "Exit customize dashboard mode" else "Customize dashboard layout",
                    tint = if (isEditing) colors.accentBright else colors.primaryText
                )
            }

            IconButton(
                onClick = onNavigateToNotifications,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("dashboard_notifications_button")
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = colors.primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                    if (unreadNotificationsCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.accentBright)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardEditToolbar(
    hasUnsavedChanges: Boolean,
    visibleCount: Int,
    totalCount: Int,
    onAddWidget: () -> Unit,
    onRestoreDefault: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_edit_toolbar"),
        shape = shapes.card,
        border = borders.accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hasUnsavedChanges) "EDIT MODE • UNSAVED CHANGES" else "EDIT MODE • ORGANIZE",
                    style = typography.labelSmall,
                    color = colors.accentBright,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "$visibleCount/$totalCount visible",
                    style = typography.labelSmall,
                    color = colors.secondaryText
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAddWidget,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("dashboard_add_widget_button"),
                    shape = shapes.button
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colors.primaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Widget", style = typography.labelLarge, color = colors.primaryText)
                }

                OutlinedButton(
                    onClick = onRestoreDefault,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("dashboard_restore_default_button"),
                    shape = shapes.button
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset", style = typography.labelLarge, color = colors.secondaryText)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("dashboard_cancel_button"),
                    shape = shapes.button
                ) {
                    Text("Cancel", style = typography.labelLarge, color = colors.secondaryText)
                }

                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("dashboard_save_button"),
                    shape = shapes.button,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentBright,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Layout", style = typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
