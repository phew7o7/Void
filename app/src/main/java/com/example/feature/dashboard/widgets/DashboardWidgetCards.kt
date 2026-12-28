package com.example.feature.dashboard.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.module.VoidModuleRegistry
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import com.example.data.settings.PrimaryEntryPoint
import com.example.domain.model.Conversation
import com.example.domain.model.MediaType
import com.example.domain.model.Notification
import com.example.domain.model.Post
import com.example.domain.model.User
import com.example.feature.community.model.Community
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetSize

@Composable
private fun WidgetHeaderRow(
    icon: ImageVector,
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    isAccentActive: Boolean = false
) {
    val colors = LocalVoidColors.current
    val typography = LocalVoidTypography.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isAccentActive) colors.accentBright else colors.mutedText.copy(alpha = 0.6f))
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = title,
                style = typography.labelMedium,
                color = colors.mutedText,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp
            )
        }

        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = typography.labelLarge,
                color = colors.accentBright,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
fun PinnedModulesWidgetCard(
    instance: DashboardWidgetInstance,
    pinnedModules: List<VoidModule>,
    onModuleClick: (VoidModule) -> Unit,
    onManageInWorld: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val displayed = pinnedModules.take(instance.config.clampedLimit(1, 8))

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            WidgetHeaderRow(
                icon = Icons.Default.Explore,
                title = instance.config.customTitle?.ifBlank { null } ?: "PINNED SECTORS",
                actionLabel = "Manage in World",
                onActionClick = onManageInWorld,
                isAccentActive = displayed.isNotEmpty()
            )

            if (displayed.isEmpty()) {
                Text(
                    text = "No sectors pinned yet. Pin sectors in World for quick shortcuts.",
                    style = typography.bodySmall,
                    color = colors.mutedText
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    items(items = displayed, key = { it.id }) { module ->
                        PinnedSectorPill(
                            module = module,
                            compact = instance.size == DashboardWidgetSize.COMPACT,
                            showBadge = instance.config.showSecondaryMetadata,
                            onClick = { onModuleClick(module) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedSectorPill(
    module: VoidModule,
    compact: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val isAvailable = module.state == ModuleState.AVAILABLE

    Row(
        modifier = Modifier
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .clip(shapes.cornerMedium)
            .background(colors.elevatedSurface.copy(alpha = 0.65f))
            .border(if (isAvailable) borders.subtle else borders.hairline, shapes.cornerMedium)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = "Pinned Sector: ${module.displayName}, ${module.state.badgeLabel}"
            }
            .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = module.icon,
            contentDescription = null,
            tint = if (isAvailable) colors.accentBright else colors.mutedText,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = module.displayName,
            style = typography.labelLarge,
            color = colors.primaryText
        )
        if (showBadge && !isAvailable) {
            Text(
                text = module.state.badgeLabel,
                style = typography.labelSmall,
                color = colors.mutedText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun LatestPostsWidgetCard(
    instance: DashboardWidgetInstance,
    posts: List<Post>,
    onOpenFeed: () -> Unit,
    onOpenPost: (Post) -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val displayedPosts = posts.take(instance.config.clampedLimit(1, 4))
    val maxLines = when (instance.size) {
        DashboardWidgetSize.COMPACT -> 1
        DashboardWidgetSize.STANDARD -> 2
        DashboardWidgetSize.EXPANDED -> 4
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            WidgetHeaderRow(
                icon = Icons.Default.Home,
                title = instance.config.customTitle?.ifBlank { null } ?: "LATEST PULSE",
                actionLabel = "Open Feed →",
                onActionClick = onOpenFeed,
                isAccentActive = displayedPosts.isNotEmpty()
            )

            if (displayedPosts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    displayedPosts.forEachIndexed { index, post ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag("dashboard_post_${post.id}")
                                .clip(shapes.cornerMedium)
                                .background(colors.elevatedSurface.copy(alpha = 0.45f))
                                .clickable(role = Role.Button, onClick = { onOpenPost(post) })
                                .semantics {
                                    role = Role.Button
                                    val likedStatus = if (post.isLiked) "liked, " else ""
                                    val mediaCount = post.resolvedMedia.size
                                    val mediaSemantics = if (mediaCount > 0) ", $mediaCount media" else ""
                                    contentDescription = "Post by ${post.authorDisplayName}: ${post.content}. $likedStatus${post.likesCount} echoes, ${post.commentCount} replies$mediaSemantics"
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = post.authorDisplayName.ifBlank { "Voyager" },
                                style = typography.titleSmall,
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = post.content,
                                style = typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = maxLines,
                                overflow = TextOverflow.Ellipsis
                            )
                            val mediaTag = remember(post.resolvedMedia) {
                                val media = post.resolvedMedia
                                when {
                                    media.isEmpty() -> null
                                    media.size == 1 && media.first().type == MediaType.VIDEO -> "Video"
                                    media.size == 1 -> "Photo"
                                    media.all { it.type == MediaType.VIDEO } -> "${media.size} videos"
                                    media.all { it.type == MediaType.IMAGE } -> "${media.size} photos"
                                    else -> "${media.size} media"
                                }
                            }
                            if (instance.config.showSecondaryMetadata || mediaTag != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                val prefix = if (post.isLiked) "Echoed • " else ""
                                val baseStats = if (instance.config.showSecondaryMetadata) {
                                    "$prefix${post.likesCount} echoes • ${post.commentCount} replies"
                                } else {
                                    ""
                                }
                                val metaLine = listOfNotNull(
                                    baseStats.takeIf { it.isNotBlank() },
                                    mediaTag
                                ).joinToString(" • ")
                                Text(
                                    text = metaLine,
                                    style = typography.labelSmall,
                                    color = if (post.isLiked) colors.accentBright else colors.mutedText
                                )
                            }
                        }
                        if (index < displayedPosts.lastIndex && instance.size == DashboardWidgetSize.COMPACT) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.borderSubtle.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "Your stream is quiet right now. Share a thought or explore the Feed.",
                    style = typography.bodySmall,
                    color = colors.mutedText
                )
            }
        }
    }
}

@Composable
fun JoinedCommunitiesWidgetCard(
    instance: DashboardWidgetInstance,
    joinedCommunities: List<Community>,
    suggestedCommunities: List<Community>,
    onCommunityClick: (String) -> Unit,
    onOpenCommunitiesHub: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val limit = instance.config.clampedLimit(1, 4)
    val listToShow = if (joinedCommunities.isNotEmpty()) joinedCommunities.take(limit) else suggestedCommunities.take(limit)
    val showingSuggestions = joinedCommunities.isEmpty()

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            WidgetHeaderRow(
                icon = Icons.Default.Person,
                title = if (showingSuggestions) "COMMUNITIES TO EXPLORE" else "YOUR COMMUNITIES",
                actionLabel = "All Circles →",
                onActionClick = onOpenCommunitiesHub,
                isAccentActive = !showingSuggestions
            )

            if (listToShow.isEmpty()) {
                Text(
                    text = "No active circles found yet. Open Communities to browse VOID enclaves.",
                    style = typography.bodySmall,
                    color = colors.mutedText
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    listToShow.forEach { community ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .clip(shapes.cornerMedium)
                                .background(colors.elevatedSurface.copy(alpha = 0.45f))
                                .clickable(role = Role.Button, onClick = { onCommunityClick(community.id) })
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Community ${community.name}, ${community.memberCount} members"
                                }
                                .padding(
                                    horizontal = 12.dp,
                                    vertical = if (instance.size == DashboardWidgetSize.COMPACT) 8.dp else 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(community.accentColor).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = community.avatarGlyph,
                                    color = Color(community.accentColor),
                                    fontSize = 15.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = community.name,
                                    style = typography.titleSmall,
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (instance.config.showSecondaryMetadata) {
                                    Text(
                                        text = "${community.handle} • ${community.memberCount} members",
                                        style = typography.labelSmall,
                                        color = colors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = colors.mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsOverviewWidgetCard(
    instance: DashboardWidgetInstance,
    unreadCount: Int,
    notifications: List<Notification>,
    onOpenNotifications: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val previewItems = notifications.take(instance.config.clampedLimit(1, 3))

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 56.dp)
                .clickable(role = Role.Button, onClick = onOpenNotifications)
                .semantics {
                    role = Role.Button
                    contentDescription = if (unreadCount > 0) "Signals and alerts: $unreadCount unread" else "Signals and alerts: all caught up"
                }
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (unreadCount > 0) colors.accentBright else colors.mutedText.copy(alpha = 0.6f))
                    )
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "SIGNALS & ALERTS",
                        style = typography.labelMedium,
                        color = colors.mutedText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(shapes.cornerSmall)
                        .background(if (unreadCount > 0) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (unreadCount > 0) "$unreadCount unread" else "All caught up",
                        style = typography.labelSmall,
                        color = if (unreadCount > 0) colors.accentBright else colors.secondaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (instance.size != DashboardWidgetSize.COMPACT && instance.config.showSecondaryMetadata) {
                if (previewItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        previewItems.forEach { item ->
                            Text(
                                text = "${item.actorDisplayName}: ${item.messagePreview ?: item.type.name.lowercase()}",
                                style = typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = "No recent alerts. Tap to review your notification log.",
                        style = typography.bodySmall,
                        color = colors.mutedText
                    )
                }
            }
        }
    }
}

@Composable
fun RecentConversationsWidgetCard(
    instance: DashboardWidgetInstance,
    currentUserId: String,
    conversations: List<Conversation>,
    onOpenConversations: () -> Unit,
    onOpenConversation: (Conversation) -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val recent = conversations.take(instance.config.clampedLimit(1, 3))

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            WidgetHeaderRow(
                icon = Icons.Default.Email,
                title = "DIRECT TRANSMISSIONS",
                actionLabel = "Inbox →",
                onActionClick = onOpenConversations,
                isAccentActive = recent.isNotEmpty()
            )

            if (recent.isEmpty()) {
                Text(
                    text = "No recent message threads. Start a conversation from a voyager's profile.",
                    style = typography.bodySmall,
                    color = colors.mutedText
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    recent.forEach { conversation ->
                        val otherProfile = conversation.getOtherParticipantProfile(currentUserId)
                        val title = otherProfile?.displayName?.ifBlank { null }
                            ?: "Thread ${conversation.id.take(6)}"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .clip(shapes.cornerMedium)
                                .background(colors.elevatedSurface.copy(alpha = 0.45f))
                                .clickable(role = Role.Button, onClick = { onOpenConversation(conversation) })
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = title,
                                style = typography.titleSmall,
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (instance.config.showSecondaryMetadata && !conversation.lastMessage.isNullOrBlank()) {
                                Text(
                                    text = conversation.lastMessage,
                                    style = typography.bodySmall,
                                    color = colors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EntryPointSelectorWidgetCard(
    instance: DashboardWidgetInstance,
    currentEntryPoint: PrimaryEntryPoint,
    onSelectEntryPoint: (PrimaryEntryPoint) -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding)
        ) {
            WidgetHeaderRow(
                icon = Icons.Default.Settings,
                title = "PREFERRED VOID ENTRY",
                isAccentActive = true
            )
            if (instance.config.showSecondaryMetadata) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Choose your starting destination when opening VOID:",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrimaryEntryPoint.entries.forEach { entryPoint ->
                    val isSelected = (entryPoint == currentEntryPoint)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectEntryPoint(entryPoint) },
                        label = {
                            Text(
                                text = entryPoint.displayName,
                                style = typography.labelLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.Transparent,
                            labelColor = colors.secondaryText,
                            selectedContainerColor = colors.accentContainer,
                            selectedLabelColor = colors.primaryText,
                            selectedLeadingIconColor = colors.accentBright
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = colors.borderSubtle,
                            selectedBorderColor = colors.accentBright.copy(alpha = 0.7f)
                        ),
                        shape = shapes.cornerSmall,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("entry_point_${entryPoint.name.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
fun WorldTelemetryWidgetCard(
    instance: DashboardWidgetInstance,
    onExploreWorld: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val totalModules = VoidModuleRegistry.allModules.size
    val activeModules = VoidModuleRegistry.allModules.count { it.state == ModuleState.AVAILABLE }
    val upcomingModules = totalModules - activeModules

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                        text = "SECTOR MAP TELEMETRY",
                        style = typography.labelMedium,
                        color = colors.mutedText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                }
                Text(
                    text = "$activeModules/$totalModules Active",
                    style = typography.labelMedium,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (instance.config.showSecondaryMetadata && instance.size != DashboardWidgetSize.COMPACT) {
                Text(
                    text = "VOID encompasses $totalModules digital sectors: $activeModules live and $upcomingModules in development.",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onExploreWorld)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Discover all sectors in World"
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Discover all sectors in World",
                    style = typography.labelLarge,
                    color = colors.accentBright,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = null,
                    tint = colors.accentBright,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun PersonalPresenceWidgetCard(
    instance: DashboardWidgetInstance,
    user: User,
    onOpenCharacterStudio: () -> Unit,
    onOpenCustomizationStudio: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_card_${instance.type.name.lowercase()}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            WidgetHeaderRow(
                icon = Icons.Default.Face,
                title = "IDENTITY & STUDIO",
                isAccentActive = true
            )
            if (instance.config.showSecondaryMetadata) {
                Text(
                    text = "Personalize ${user.displayName.ifBlank { "your" }}'s 3D vessel or VOID studio tokens.",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .clip(shapes.cornerMedium)
                        .background(colors.elevatedSurface.copy(alpha = 0.6f))
                        .border(borders.hairline, shapes.cornerMedium)
                        .clickable(role = Role.Button, onClick = onOpenCharacterStudio)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Vessel Studio",
                        style = typography.labelLarge,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .clip(shapes.cornerMedium)
                        .background(colors.elevatedSurface.copy(alpha = 0.6f))
                        .border(borders.hairline, shapes.cornerMedium)
                        .clickable(role = Role.Button, onClick = onOpenCustomizationStudio)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Studio",
                        style = typography.labelLarge,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
