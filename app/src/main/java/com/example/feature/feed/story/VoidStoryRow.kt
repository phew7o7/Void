package com.example.feature.feed.story

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.UserStoryGroup

/**
 * VOID Story Row
 *
 * Compact horizontal carousel of orbital stories positioned above the Feed stream.
 * Features dark smoked glass, specular luminous event-horizon rings for unread states,
 * non-color geometric indicators, and complete accessibility semantics.
 */
@Composable
fun VoidStoryRow(
    storyGroups: List<UserStoryGroup>,
    onStoryGroupClick: (UserStoryGroup) -> Unit,
    onCreateStoryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (storyGroups.isEmpty()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("void_story_row")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(
                items = storyGroups,
                key = { it.authorId }
            ) { group ->
                StoryAvatarItem(
                    group = group,
                    onClick = {
                        if (group.isCurrentUser && group.stories.isEmpty()) {
                            onCreateStoryClick()
                        } else {
                            onStoryGroupClick(group)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StoryAvatarItem(
    group: UserStoryGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark
    val interactionSource = remember { MutableInteractionSource() }

    val hasUnviewed = group.hasUnviewedStories
    val isCurrentUser = group.isCurrentUser

    val ringBorder = when {
        isCurrentUser && group.stories.isEmpty() -> BorderStroke(
            1.2.dp,
            colors.borderSubtle.copy(alpha = 0.7f)
        )
        hasUnviewed -> BorderStroke(
            1.8.dp,
            if (isDark) {
                Brush.sweepGradient(
                    listOf(
                        Color.White.copy(alpha = 0.95f),
                        colors.accentBright,
                        Color.White.copy(alpha = 0.95f)
                    )
                )
            } else {
                Brush.sweepGradient(
                    listOf(
                        colors.accentBright,
                        colors.accent,
                        colors.accentBright
                    )
                )
            }
        )
        else -> BorderStroke(
            1.dp,
            colors.borderSubtle.copy(alpha = 0.45f)
        )
    }

    val stateDescription = when {
        isCurrentUser && group.stories.isEmpty() -> "Your story, tap to add an echo"
        isCurrentUser -> "Your story, ${group.stories.size} echoes"
        hasUnviewed -> "${group.authorDisplayName}, unread story"
        else -> "${group.authorDisplayName}, viewed story"
    }

    Column(
        modifier = modifier
            .width(66.dp)
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 32.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                role = Role.Button
                contentDescription = stateDescription
            }
            .testTag("story_avatar_${group.authorId}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Orbital Event-Horizon Ring
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.03f))
                    .border(ringBorder, CircleShape)
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                // Inner Avatar Orb
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1E2224) else Color(0xFFE2E6E8)),
                    contentAlignment = Alignment.Center
                ) {
                    val avatarUrl = group.authorAvatarUrl
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = (group.authorDisplayName.firstOrNull() ?: 'V').uppercase(),
                            color = colors.primaryText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Non-color indicators:
            // 1. Plus indicator for empty user story
            if (isCurrentUser && group.stories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (isDark) colors.primaryText else colors.accentBright)
                        .border(BorderStroke(1.5.dp, colors.background), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = if (isDark) colors.background else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else if (hasUnviewed && !isCurrentUser) {
                // 2. Micro geometric halo pip at top-right for accessibility distinction without color reliance
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color.White else colors.accentBright)
                        .border(BorderStroke(1.dp, colors.background), CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Author Name or "Your Story"
        Text(
            text = if (isCurrentUser) "Your Story" else group.authorDisplayName,
            color = if (hasUnviewed) colors.primaryText else colors.secondaryText,
            fontSize = 10.5.sp,
            fontWeight = if (hasUnviewed) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
