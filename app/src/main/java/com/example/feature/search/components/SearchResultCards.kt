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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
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
import com.example.core.ui.media.VoidImageFrame
import com.example.core.ui.media.VoidMediaPresentationMode
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import com.example.domain.model.Post
import com.example.domain.model.PublicProfile
import com.example.domain.model.VoidMedia
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMembershipStatus
import com.example.feature.community.model.CommunityType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SearchSectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val typography = LocalVoidTypography.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
                    text = title.uppercase(),
                    style = typography.labelMedium,
                    color = colors.mutedText,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = typography.bodySmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = typography.labelLarge,
                color = colors.accentBright,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                    .clickable(role = Role.Button, onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
fun SearchPersonCard(
    profile: PublicProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    val safeName = profile.displayName.ifBlank { "Voyager" }
    val initial = safeName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
    val publicIdentifier = profile.handle?.let {
        if (it.startsWith("@")) it else "@$it"
    } ?: "ID • ${profile.uid.take(8)}"

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_person_${profile.uid}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 68.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = "Open profile for $safeName, $publicIdentifier, ${profile.followersCount} followers"
                }
                .padding(spacing.cardContentPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.accentContainer)
                    .border(borders.accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = typography.titleMedium,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = safeName,
                        style = typography.titleSmall,
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = publicIdentifier,
                        style = typography.labelSmall,
                        color = colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!profile.bio.isNullOrBlank()) {
                    Text(
                        text = profile.bio,
                        style = typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "${profile.followersCount} followers • ${profile.followingCount} following",
                    style = typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier
                    .clip(shapes.cornerExtraSmall)
                    .background(colors.elevatedSurface.copy(alpha = 0.65f))
                    .border(borders.hairline, shapes.cornerExtraSmall)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (profile.isFollowing) "Following" else "Profile",
                    style = typography.labelSmall,
                    color = if (profile.isFollowing) colors.accentBright else colors.secondaryText,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open profile",
                    tint = colors.mutedText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun SearchPostCard(
    post: Post,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    val authorLabel = post.authorDisplayName.ifBlank { "Voyager" }
    val initial = authorLabel.firstOrNull()?.uppercaseChar()?.toString() ?: "V"
    val timestampLabel = formatSearchTimestamp(post.createdAt)

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_post_${post.id}"),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 68.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    role = Role.Button
                    val likedStatus = if (post.isLiked) "liked, " else ""
                    contentDescription = "Public post by $authorLabel: ${post.content}. $likedStatus${post.likesCount} echoes, ${post.commentCount} replies."
                }
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.elevatedSurface.copy(alpha = 0.75f))
                        .border(borders.subtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        style = typography.labelMedium,
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = authorLabel,
                    style = typography.titleSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    modifier = Modifier
                        .clip(shapes.cornerExtraSmall)
                        .background(colors.elevatedSurface.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = colors.accentBright,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "PUBLIC",
                        style = typography.labelSmall,
                        fontSize = 8.5.sp,
                        color = colors.mutedText,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (timestampLabel.isNotBlank()) {
                    Text(
                        text = timestampLabel,
                        style = typography.labelSmall,
                        color = colors.mutedText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = post.content,
                    style = typography.bodyMedium,
                    color = colors.secondaryText,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val firstMedia = post.resolvedMedia.firstOrNull()
                if (firstMedia != null) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(shapes.cornerSmall)
                            .border(borders.hairline, shapes.cornerSmall)
                            .background(colors.elevatedSurface.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        when (firstMedia) {
                            is VoidMedia.Image -> {
                                VoidImageFrame(
                                    media = firstMedia,
                                    mode = VoidMediaPresentationMode.COMPACT_THUMBNAIL,
                                    testTag = "search_post_thumb_${post.id}",
                                    modifier = Modifier.size(60.dp)
                                )
                            }
                            is VoidMedia.Video -> {
                                val poster = firstMedia.thumbnailUrl?.takeIf { it.isNotBlank() }
                                if (poster != null) {
                                    VoidImageFrame(
                                        media = VoidMedia.Image(id = firstMedia.id, url = poster),
                                        mode = VoidMediaPresentationMode.COMPACT_THUMBNAIL,
                                        testTag = "search_post_thumb_${post.id}",
                                        modifier = Modifier.size(60.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "Video attachment",
                                    tint = colors.accentBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (post.resolvedMedia.size > 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .clip(shapes.cornerExtraSmall)
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "+${post.resolvedMedia.size - 1}",
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (post.likesCount > 0 || post.commentCount > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (post.isLiked) "Echoed" else "Echoes",
                                tint = if (post.isLiked) Color(0xFFE53935) else colors.mutedText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${post.likesCount}",
                                style = typography.labelSmall,
                                color = if (post.isLiked) colors.primaryText else colors.mutedText
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Replies",
                                tint = colors.mutedText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${post.commentCount}",
                                style = typography.labelSmall,
                                color = colors.mutedText
                            )
                        }
                    } else {
                        Text(
                            text = "Public post • Open thread",
                            style = typography.labelSmall,
                            color = colors.mutedText
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open post thread",
                    tint = colors.mutedText,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun SearchCommunityCard(
    community: Community,
    onClick: () -> Unit,
    onToggleJoin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    val isPrivate = community.type == CommunityType.PRIVATE_GROUP
    val isMember = community.isMember || community.membershipStatus == CommunityMembershipStatus.JOINED
    val isPending = community.membershipStatus == CommunityMembershipStatus.PENDING_APPROVAL

    val membershipStatusLabel = when {
        isMember -> "MEMBER"
        isPending -> "PENDING"
        isPrivate -> "RESTRICTED"
        else -> "OPEN"
    }

    val actionLabel = when {
        isMember -> "Joined"
        isPending -> "Requested"
        isPrivate -> "Request"
        else -> "Join"
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_community_${community.id}"),
        shape = shapes.card,
        border = if (isMember) borders.accent else borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = "Open community ${community.name}, ${if (isPrivate) "Private" else "Public"}, $membershipStatusLabel, ${community.memberCount} members"
                }
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(community.accentColor).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = community.avatarGlyph,
                        color = Color(community.accentColor),
                        fontSize = 18.sp
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        Row(
                            modifier = Modifier
                                .clip(shapes.cornerExtraSmall)
                                .background(colors.elevatedSurface.copy(alpha = 0.7f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isPrivate) Icons.Default.Lock else Icons.Default.Public,
                                contentDescription = null,
                                tint = if (isPrivate) colors.warning else colors.accentBright,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = if (isPrivate) "PRIVATE" else "PUBLIC",
                                style = typography.labelSmall,
                                fontSize = 8.5.sp,
                                color = colors.mutedText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${community.handle} • ${community.memberCount} members",
                            style = typography.labelSmall,
                            color = colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• $membershipStatusLabel",
                            style = typography.labelSmall,
                            color = if (isMember) colors.accentBright else colors.secondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                OutlinedButton(
                    onClick = onToggleJoin,
                    modifier = Modifier
                        .sizeIn(minWidth = 84.dp, minHeight = 48.dp)
                        .testTag("search_community_join_${community.id}"),
                    shape = shapes.buttonCompact,
                    border = BorderStroke(
                        1.dp,
                        if (isMember) colors.accentBright.copy(alpha = 0.55f) else colors.borderSubtle
                    )
                ) {
                    Text(
                        text = actionLabel,
                        style = typography.labelLarge,
                        color = if (isMember) colors.accentBright else colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = if (isPrivate && !isMember) {
                    "${community.tagline} (Private enclave — internal transmissions restricted to members)"
                } else {
                    community.tagline
                },
                style = typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchModuleCard(
    module: VoidModule,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current
    val isAvailable = module.state == ModuleState.AVAILABLE
    val isSetup = module.state == ModuleState.REQUIRES_SETUP

    val stateAccent = when {
        isAvailable -> colors.accentBright
        isSetup -> colors.warning
        else -> colors.mutedText
    }
    val actionHint = when {
        isAvailable -> "Open"
        isSetup -> "Setup"
        else -> "Details"
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_module_${module.id}"),
        shape = shapes.card,
        border = if (isAvailable) borders.subtle else borders.hairline
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 68.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    role = Role.Button
                    contentDescription = "Module ${module.displayName}, ${module.category.displayName}, ${module.state.badgeLabel}, $actionHint"
                }
                .padding(spacing.cardContentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isAvailable) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.65f))
                    .border(if (isAvailable) borders.accent else borders.subtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = module.icon,
                    contentDescription = null,
                    tint = stateAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                            color = stateAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = module.description,
                    style = typography.bodySmall,
                    color = colors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = module.category.displayName,
                        style = typography.labelSmall,
                        color = colors.accentBright
                    )
                    module.interestTags.take(2).forEach { tag ->
                        Text(
                            text = "• $tag",
                            style = typography.labelSmall,
                            color = colors.mutedText
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(shapes.cornerExtraSmall)
                    .background(if (isAvailable) colors.accentContainer else colors.elevatedSurface.copy(alpha = 0.65f))
                    .border(borders.hairline, shapes.cornerExtraSmall)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionHint,
                    style = typography.labelSmall,
                    color = if (isAvailable) colors.primaryText else stateAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun SearchSectionLoadingCard(
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.accentBright
            )
            Text(
                text = label,
                style = typography.bodySmall,
                color = colors.secondaryText
            )
        }
    }
}

@Composable
fun SearchSectionErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "search_error_card"
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = message,
                style = typography.bodySmall,
                color = colors.error
            )
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .testTag("${testTag}_retry"),
                shape = shapes.buttonCompact,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentBright,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry", style = typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun SearchEmptyCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    testTag: String = "search_empty_card"
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val spacing = LocalVoidSpacing.current
    val typography = LocalVoidTypography.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = shapes.card,
        border = borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = typography.titleSmall,
                color = colors.primaryText,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = typography.bodySmall,
                color = colors.secondaryText
            )
        }
    }
}

private fun formatSearchTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val diff = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "just now"
        diff < 60 * 60_000L -> "${diff / 60_000L}m"
        diff < 24 * 60 * 60_000L -> "${diff / (60 * 60_000L)}h"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
