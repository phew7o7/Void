package com.example.feature.feed.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.media.VoidFullscreenImageViewer
import com.example.core.ui.media.VoidMediaGallery
import com.example.core.ui.media.VoidMediaPresentationMode
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.util.PostShareHelper
import com.example.domain.model.Post
import com.example.domain.model.VoidMedia
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * VOID Redesigned Stream Post Element
 *
 * Seamlessly integrated into the environment. Rather than an isolated framed card,
 * it flows naturally down the stream with delicate boundary lines and open space.
 *
 * Strict visual priority:
 * 1. CONTENT FIRST (prominent readable typography & uncropped media)
 * 2. IDENTITY SECOND (refined avatar orb & quiet display name)
 * 3. METADATA THIRD (subordinate timestamp & details placed gently below content)
 */
@Composable
fun VoidPostItem(
    post: Post,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onAuthorClick: () -> Unit = {},
    onDeleteClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onCopyFeedback: ((String) -> Unit)? = null,
    hideActionLabel: String = "Hide from session",
    contextBadge: String? = null,
    communityId: String? = null,
    isLikeEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val isDark = colors.isDark
    val context = LocalContext.current

    var isMenuExpanded by remember { mutableStateOf(false) }
    var isHideConfirmOpen by remember { mutableStateOf(false) }
    var fullscreenImagesState by remember { mutableStateOf<Pair<List<VoidMedia.Image>, Int>?>(null) }

    val triggerShare = remember(post, onShareClick, context, contextBadge) {
        {
            if (onShareClick != null) {
                onShareClick()
            } else {
                PostShareHelper.sharePost(context, post, contextBadge)
                    .onFailure { onCopyFeedback?.invoke("Unable to open share sheet.") }
                Unit
            }
        }
    }

    if (isHideConfirmOpen && onDeleteClick != null) {
        VoidHidePostConfirmDialog(
            onConfirm = {
                isHideConfirmOpen = false
                onDeleteClick()
            },
            onDismiss = { isHideConfirmOpen = false }
        )
    }

    fullscreenImagesState?.let { (images, startIndex) ->
        VoidFullscreenImageViewer(
            images = images,
            initialIndex = startIndex,
            onDismiss = { fullscreenImagesState = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_item_${post.id}")
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        // 1. Identity Header (Subordinate to content, no dominating technical UIDs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .sizeIn(minHeight = 48.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(radius = 24.dp),
                        role = Role.Button,
                        onClick = onAuthorClick
                    )
                    .semantics {
                        role = Role.Button
                        contentDescription = "Profile of ${post.authorDisplayName}"
                    }
            ) {
                // Avatar Orb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f))
                        .border(BorderStroke(0.8.dp, Color.White.copy(alpha = if (isDark) 0.14f else 0.22f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (post.authorDisplayName.firstOrNull() ?: 'V').uppercase(),
                        color = colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = post.authorDisplayName,
                        color = colors.primaryText,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    )
                    if (!contextBadge.isNullOrBlank()) {
                        Text(
                            text = contextBadge,
                            color = colors.accentBright,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Compact Contextual Overflow Menu
            Box {
                IconButton(
                    onClick = { isMenuExpanded = true },
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
                        .testTag("post_menu_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Post options",
                        tint = colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                VoidPostActionsDropdown(
                    expanded = isMenuExpanded,
                    post = post,
                    communityId = communityId,
                    hideActionLabel = hideActionLabel,
                    onDismiss = { isMenuExpanded = false },
                    onShareClick = triggerShare,
                    onFeedback = onCopyFeedback,
                    onRequestHide = if (onDeleteClick != null) {
                        { isHideConfirmOpen = true }
                    } else null
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 2. PRIMARY VISUAL FOCUS: Post Content (Expressive, readable, spacious)
        Text(
            text = post.content,
            color = colors.primaryText,
            fontSize = 15.5.sp,
            lineHeight = 23.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCommentClick
                )
        )

        // Optional Media (Unified VOID gallery supporting images, carousels, and videos)
        val resolvedMedia = post.resolvedMedia
        if (resolvedMedia.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            VoidMediaGallery(
                media = resolvedMedia,
                postId = post.id,
                mode = VoidMediaPresentationMode.FEED_PREVIEW,
                onOpenFullscreenImage = { images, index ->
                    fullscreenImagesState = images to index
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Subordinate Secondary Metadata (Timestamp placed BELOW content)
        val dateFormatted = remember(post.createdAt) {
            if (post.createdAt > 0L) {
                SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(post.createdAt))
            } else "Just now"
        }

        Text(
            text = dateFormatted,
            color = colors.mutedText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal
        )

        Spacer(modifier = Modifier.height(4.dp))

        // 4. Interactive Action Row: Icon-first, touch target >= 48dp, counts alongside
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VoidLikeActionButton(
                isLiked = post.isLiked,
                likesCount = post.likesCount,
                enabled = isLikeEnabled,
                onClick = onLikeClick,
                testTag = "like_button_${post.id}"
            )

            VoidCommentCountControl(
                commentsCount = post.commentCount,
                onClick = onCommentClick,
                testTag = "comment_button_${post.id}"
            )

            VoidShareActionButton(
                onClick = triggerShare,
                testTag = "share_button_${post.id}"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Gentle hairline stream separator to avoid box-card appearance
        HorizontalDivider(
            thickness = 0.5.dp,
            color = colors.borderSubtle.copy(alpha = 0.22f)
        )
    }
}
