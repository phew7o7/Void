package com.example.feature.feed.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.util.PostShareHelper
import com.example.domain.model.Post

private val VoidLikedColor = Color(0xFFE53935)

/**
 * Shared VOID reaction (Echo / Like) control used consistently across Feed, Post Detail,
 * Profile, and Community screens.
 */
@Composable
fun VoidLikeActionButton(
    isLiked: Boolean,
    likesCount: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconSize: Dp = 19.dp,
    textSize: TextUnit = 12.sp,
    testTag: String? = null,
    countTestTag: String? = null
) {
    val colors = LocalVoidColors.current
    val motion = LocalVoidMotion.current

    val likeScale = if (motion.level == MotionLevel.OFF || motion.level == MotionLevel.REDUCED) {
        1.0f
    } else {
        animateFloatAsState(
            targetValue = if (isLiked) 1.14f else 1.0f,
            animationSpec = motion.springSpec(),
            label = "VoidLikeScale"
        ).value
    }

    val tint = if (isLiked) VoidLikedColor else colors.secondaryText

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(radius = 24.dp),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                role = Role.Button
                contentDescription = if (isLiked) {
                    "Unlike echo, $likesCount echoes"
                } else {
                    "Echo post, $likesCount echoes"
                }
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .scale(likeScale)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$likesCount",
            color = tint,
            fontSize = textSize,
            fontWeight = if (isLiked) FontWeight.SemiBold else FontWeight.Normal,
            modifier = if (countTestTag != null) Modifier.testTag(countTestTag) else Modifier
        )
    }
}

/**
 * Shared VOID comment/reflection counter control. Interactive when [onClick] is provided;
 * informational indicator when null (e.g. inside Post Detail header).
 */
@Composable
fun VoidCommentCountControl(
    commentsCount: Long,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    iconSize: Dp = 18.dp,
    textSize: TextUnit = 12.sp,
    testTag: String? = null,
    countTestTag: String? = null
) {
    val colors = LocalVoidColors.current
    val baseModifier = modifier
        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(radius = 24.dp),
                    role = Role.Button,
                    onClick = onClick
                )
            } else {
                m
            }
        }
        .semantics {
            if (onClick != null) {
                role = Role.Button
            }
            contentDescription = "Reflections, $commentsCount comments"
        }
        .let { m -> if (testTag != null) m.testTag(testTag) else m }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = baseModifier
    ) {
        Icon(
            imageVector = Icons.Outlined.ChatBubbleOutline,
            contentDescription = null,
            tint = colors.secondaryText,
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$commentsCount",
            color = colors.secondaryText,
            fontSize = textSize,
            fontWeight = FontWeight.Normal,
            modifier = if (countTestTag != null) Modifier.testTag(countTestTag) else Modifier
        )
    }
}

/**
 * Shared VOID share button meeting minimum 48.dp touch target requirements.
 */
@Composable
fun VoidShareActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 18.dp,
    testTag: String? = null
) {
    val colors = LocalVoidColors.current
    IconButton(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .let { m -> if (testTag != null) m.testTag(testTag) else m }
    ) {
        Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = "Share post",
            tint = colors.secondaryText,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Consistent overflow actions menu used identically across Feed, Profile, Community, and Post Detail.
 * Exposes only honest, supported actions: Share echo, Copy echo text, Copy post link, and optional
 * session-level hide action.
 */
@Composable
fun VoidPostActionsDropdown(
    expanded: Boolean,
    post: Post,
    communityId: String? = null,
    hideActionLabel: String = "Hide from session",
    onDismiss: () -> Unit,
    onShareClick: () -> Unit,
    onFeedback: ((String) -> Unit)? = null,
    onRequestHide: (() -> Unit)? = null
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val clipboardManager = LocalClipboardManager.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .background(colors.glassSurface)
            .border(borders.subtle, RoundedCornerShape(12.dp))
    ) {
        DropdownMenuItem(
            text = { Text("Share echo", color = colors.primaryText, fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Share,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            },
            onClick = {
                onDismiss()
                onShareClick()
            },
            colors = MenuDefaults.itemColors(textColor = colors.primaryText)
        )

        DropdownMenuItem(
            text = { Text("Copy echo text", color = colors.primaryText, fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            },
            onClick = {
                clipboardManager.setText(AnnotatedString(post.content))
                onDismiss()
                onFeedback?.invoke("Echo text copied.")
            },
            colors = MenuDefaults.itemColors(textColor = colors.primaryText)
        )

        DropdownMenuItem(
            text = { Text("Copy post link", color = colors.primaryText, fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Link,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            },
            onClick = {
                clipboardManager.setText(
                    AnnotatedString(
                        PostShareHelper.buildPostReference(
                            postId = post.id,
                            communityId = communityId
                        )
                    )
                )
                onDismiss()
                onFeedback?.invoke("Post reference copied.")
            },
            colors = MenuDefaults.itemColors(textColor = colors.primaryText)
        )

        if (onRequestHide != null) {
            DropdownMenuItem(
                text = { Text(hideActionLabel, color = colors.secondaryText, fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = {
                    onDismiss()
                    onRequestHide()
                },
                colors = MenuDefaults.itemColors(textColor = colors.secondaryText)
            )
        }
    }
}

@Composable
fun VoidHidePostConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val isDark = colors.isDark

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Hide echo from stream?",
                color = colors.primaryText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "This hides the post from your current session view. Refreshing the stream will restore it.",
                color = colors.secondaryText,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.sizeIn(minHeight = 48.dp)
            ) {
                Text(
                    text = "Hide",
                    color = if (isDark) colors.background else Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minHeight = 48.dp)
            ) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
        containerColor = colors.glassSurface,
        shape = RoundedCornerShape(18.dp)
    )
}

/**
 * Floating Glass interaction feedback banner used across Feed, Post Detail, Profile, and Community screens.
 */
@Composable
fun VoidInteractionFeedbackPill(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "interaction_feedback_banner"
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current

    GlassSurface(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onDismiss)
            .semantics {
                role = Role.Button
                contentDescription = "$message. Dismiss notice"
            }
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        border = borders.accent
    ) {
        Text(
            text = message,
            color = colors.primaryText,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}
