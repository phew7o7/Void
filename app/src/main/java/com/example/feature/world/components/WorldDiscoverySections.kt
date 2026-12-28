package com.example.feature.world.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidInterestTags
import com.example.core.ui.module.VoidModule
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import androidx.compose.runtime.remember
import com.example.domain.model.MediaType
import com.example.domain.model.Post
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityType
import com.example.feature.world.discovery.WorldDiscoveryRecommendations

@Composable
fun WorldRecommendedSection(
    recommendations: WorldDiscoveryRecommendations,
    onModuleClick: (VoidModule) -> Unit,
    onOpenInterestsDialog: () -> Unit
) {
    val colors = LocalVoidColors.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    // Exploratory borderless band with individual GlassSurface carousel cards (no nested GlassSurface)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_recommended_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (recommendations.isPersonalized) "RECOMMENDED FOR YOU" else "ECOSYSTEM SPOTLIGHT",
                    style = typography.labelSmall,
                    color = colors.mutedText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = recommendations.basisLabel,
                    style = typography.bodySmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onOpenInterestsDialog,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("world_interests_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Customize discovery interests",
                    tint = colors.accentBright
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.itemSpacing)
        ) {
            items(
                items = recommendations.recommendedModules,
                key = { "rec_${it.id}" }
            ) { module ->
                RecommendedModuleCard(
                    module = module,
                    onClick = { onModuleClick(module) }
                )
            }
        }
    }
}

@Composable
private fun RecommendedModuleCard(
    module: VoidModule,
    onClick: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val isAvailable = module.state == ModuleState.AVAILABLE

    GlassSurface(
        shape = shapes.card,
        border = if (isAvailable) borders.subtle else borders.hairline,
        modifier = Modifier
            .width(204.dp)
            .testTag("recommended_module_${module.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 122.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = "Recommended sector ${module.displayName}, ${module.state.badgeLabel}"
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isAvailable) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.65f))
                        .border(if (isAvailable) borders.accent else borders.subtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = module.icon,
                        contentDescription = null,
                        tint = if (isAvailable) colors.accentBright else colors.secondaryText,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(shapes.cornerExtraSmall)
                        .background(if (isAvailable) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = module.state.badgeLabel,
                        style = typography.labelSmall,
                        fontSize = 9.sp,
                        color = if (isAvailable) colors.accentBright else colors.mutedText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }
            }

            Text(
                text = module.displayName,
                style = typography.titleSmall,
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = module.description,
                style = typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WorldCommunitiesDiscoverySection(
    communities: List<Community>,
    onCommunityClick: (String) -> Unit,
    onToggleJoin: (Community) -> Unit,
    onExploreAllCommunities: () -> Unit
) {
    val colors = LocalVoidColors.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    if (communities.isEmpty()) return

    // Exploratory borderless band with individual GlassSurface community cards (no nested GlassSurface)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_communities_section"),
        verticalArrangement = Arrangement.spacedBy(spacing.xs)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DISCOVER COMMUNITIES",
                    style = typography.labelSmall,
                    color = colors.mutedText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Active VOID circles & enclaves",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
            }

            Text(
                text = "All Circles →",
                style = typography.labelLarge,
                color = colors.accentBright,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onExploreAllCommunities)
                    .padding(horizontal = 6.dp, vertical = 14.dp)
                    .testTag("world_all_communities_button")
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing.itemSpacing)
        ) {
            items(
                items = communities,
                key = { "world_comm_${it.id}" }
            ) { community ->
                WorldCommunityCard(
                    community = community,
                    onOpen = { onCommunityClick(community.id) },
                    onToggleJoin = { onToggleJoin(community) }
                )
            }
        }
    }
}

@Composable
private fun WorldCommunityCard(
    community: Community,
    onOpen: () -> Unit,
    onToggleJoin: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    val actionLabel = when {
        community.isMember || community.membershipStatus == CommunityMembershipStatus.JOINED -> "Joined"
        community.membershipStatus == CommunityMembershipStatus.PENDING_APPROVAL -> "Requested"
        community.type == CommunityType.PRIVATE_GROUP -> "Request"
        else -> "Join"
    }
    val typeLabel = if (community.type == CommunityType.PRIVATE_GROUP) "PRIVATE" else "PUBLIC"
    val voyagerSubtitle = if (community.activeVoyagersCount > 0) {
        "${community.memberCount} voyagers • ${community.activeVoyagersCount} active"
    } else {
        "${community.memberCount} voyagers"
    }

    GlassSurface(
        shape = shapes.card,
        border = if (community.isMember) borders.accent else borders.subtle,
        modifier = Modifier
            .width(240.dp)
            .testTag("world_community_card_${community.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(community.accentColor).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = community.avatarGlyph,
                        color = Color(community.accentColor),
                        fontSize = 16.sp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = community.name,
                            style = typography.titleSmall,
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(shapes.cornerExtraSmall)
                                .background(colors.elevatedSurface.copy(alpha = 0.7f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = typeLabel,
                                style = typography.labelSmall,
                                fontSize = 8.sp,
                                color = colors.mutedText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = voyagerSubtitle,
                        style = typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = community.tagline,
                style = typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            OutlinedButton(
                onClick = onToggleJoin,
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("world_join_community_${community.id}"),
                shape = shapes.buttonCompact,
                border = BorderStroke(
                    1.dp,
                    if (community.isMember) colors.accentBright.copy(alpha = 0.55f) else colors.borderSubtle
                )
            ) {
                Text(
                    text = actionLabel,
                    style = typography.labelLarge,
                    color = if (community.isMember) colors.accentBright else colors.primaryText,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun WorldRecentEchoesSection(
    posts: List<Post>,
    onPostClick: (Post) -> Unit,
    onOpenFeed: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    val featuredPosts = posts.take(2)
    if (featuredPosts.isEmpty()) return

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("world_recent_echoes_section"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT ECOSYSTEM SIGNALS",
                    style = typography.labelSmall,
                    color = colors.mutedText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "Open Feed →",
                    style = typography.labelLarge,
                    color = colors.accentBright,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable(role = Role.Button, onClick = onOpenFeed)
                        .padding(horizontal = 6.dp, vertical = 14.dp)
                )
            }

            featuredPosts.forEachIndexed { index, post ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .testTag("world_post_${post.id}")
                        .clip(shapes.cornerSmall)
                        .background(colors.elevatedSurface.copy(alpha = 0.55f))
                        .clickable(role = Role.Button, onClick = { onPostClick(post) })
                        .semantics {
                            role = Role.Button
                            val likedStatus = if (post.isLiked) "echoed, " else ""
                            val mediaCount = post.resolvedMedia.size
                            val mediaSemantics = if (mediaCount > 0) ", $mediaCount media" else ""
                            contentDescription = "Signal by ${post.authorDisplayName.ifBlank { "Voyager" }}: ${post.content}. $likedStatus${post.likesCount} echoes, ${post.commentCount} replies$mediaSemantics"
                        }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val mediaBadge = remember(post.resolvedMedia) {
                        val media = post.resolvedMedia
                        when {
                            media.isEmpty() -> null
                            media.size == 1 && media.first().type == MediaType.VIDEO -> " • Video"
                            media.size == 1 -> " • Photo"
                            else -> " • ${media.size} media"
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = post.authorDisplayName.ifBlank { "Voyager" },
                            style = typography.titleSmall,
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val prefix = if (post.isLiked) "Echoed • " else ""
                        Text(
                            text = "$prefix${post.likesCount} echoes • ${post.commentCount} replies${mediaBadge ?: ""}",
                            style = typography.labelSmall,
                            color = if (post.isLiked) colors.accentBright else colors.mutedText
                        )
                    }
                    Text(
                        text = post.content,
                        style = typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (index < featuredPosts.lastIndex) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.borderSubtle.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldInterestsDialog(
    selectedInterests: Set<String>,
    personalizeDiscovery: Boolean,
    onToggleInterest: (String) -> Unit,
    onTogglePersonalizeDiscovery: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .padding(spacing.lg)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("world_interests_dialog"),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = shapes.dialog,
                border = borders.subtle
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "WORLD DISCOVERY",
                                style = typography.labelSmall,
                                color = colors.mutedText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = "Interests & Recommendations",
                                style = typography.titleMedium,
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close discovery preferences",
                                tint = colors.secondaryText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shapes.cornerSmall)
                            .background(colors.elevatedSurface.copy(alpha = 0.5f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Personalize Discovery",
                                style = typography.titleSmall,
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Use your selected interests, pinned sectors, and recent spaces to highlight new territories.",
                                style = typography.bodySmall,
                                color = colors.secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = personalizeDiscovery,
                            onCheckedChange = onTogglePersonalizeDiscovery,
                            modifier = Modifier.testTag("personalize_discovery_switch")
                        )
                    }

                    Text(
                        text = "Your Interests (${selectedInterests.size} active)",
                        style = typography.titleSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VoidInterestTags.ALL.forEach { tag ->
                            val selected = selectedInterests.contains(tag)
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleInterest(tag) },
                                label = { Text(tag, style = typography.labelLarge) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accentContainer,
                                    selectedLabelColor = colors.primaryText,
                                    labelColor = colors.secondaryText
                                ),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("interest_chip_${tag.lowercase()}")
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("world_interests_done"),
                        shape = shapes.button,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBright,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Done", style = typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
