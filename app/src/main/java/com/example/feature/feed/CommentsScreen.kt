package com.example.feature.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.core.ui.components.SingularityIndicator
import com.example.core.ui.media.VoidFullscreenImageViewer
import com.example.core.ui.media.VoidMediaGallery
import com.example.core.ui.media.VoidMediaPresentationMode
import com.example.domain.model.VoidMedia
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.VoidTheme
import com.example.core.util.PostShareHelper
import com.example.domain.model.Comment
import com.example.domain.model.CommentValidator
import com.example.domain.model.Post
import com.example.feature.feed.components.VoidCommentCountControl
import com.example.feature.feed.components.VoidInteractionFeedbackPill
import com.example.feature.feed.components.VoidLikeActionButton
import com.example.feature.feed.components.VoidPostActionsDropdown
import com.example.feature.feed.components.VoidShareActionButton
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * VOID Unified Post Detail & Thread Screen
 *
 * Extends the VOID Feed into a cohesive single-post + 1-level reflection space:
 * - Resolves posts directly (Feed, Profile, Search, Notifications, Dashboard, World, Communities)
 * - Respects PRIVATE_GROUP access controls
 * - Sharesheet + Clipboard actions with genuine feedback
 * - MotionLevel-aware reactions synchronized with Feed
 * - Minimum 48.dp touch targets and TalkBack semantics throughout
 */
@Composable
fun CommentsScreen(
    post: Post?,
    uiState: CommentsUiState,
    onNavigateBack: () -> Unit,
    onInputTextChanged: (String) -> Unit,
    onReplyToComment: (Comment) -> Unit,
    onCancelReply: () -> Unit,
    onSubmitComment: () -> Unit,
    onLikePost: ((Post) -> Unit)? = null,
    onAuthorClick: (String) -> Unit = {},
    onRefresh: () -> Unit = {},
    onLoadMore: () -> Unit = {},
    onRetry: () -> Unit = {},
    onClearFeedback: () -> Unit = {},
    onShowFeedback: (String) -> Unit = {},
    onDismissHighlight: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val shapes = VoidTheme.shapes
    val motion = VoidTheme.motion
    val isDark = colors.isDark
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val effectivePost = uiState.post ?: post
    var isMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.feedbackMessage) {
        if (uiState.feedbackMessage != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    val dedupedComments = remember(uiState.comments) {
        uiState.comments.distinctBy { it.id }
    }
    val topLevelComments = remember(dedupedComments) {
        dedupedComments.filter { it.parentCommentId == null }
    }
    val repliesByParent = remember(dedupedComments) {
        dedupedComments.filter { it.parentCommentId != null }.groupBy { it.parentCommentId!! }
    }
    val isHighlightMissing = remember(
        uiState.highlightedCommentId,
        uiState.isLoading,
        uiState.isRefreshing,
        uiState.isPrivateRestricted,
        uiState.errorMessage,
        effectivePost,
        dedupedComments
    ) {
        uiState.highlightedCommentId != null &&
            effectivePost != null &&
            !uiState.isPrivateRestricted &&
            !uiState.isLoading &&
            !uiState.isRefreshing &&
            uiState.errorMessage == null &&
            dedupedComments.none { it.id == uiState.highlightedCommentId }
    }

    var scrolledHighlightId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(uiState.highlightedCommentId, topLevelComments, repliesByParent) {
        val targetId = uiState.highlightedCommentId
        if (targetId != null && scrolledHighlightId != targetId) {
            val targetComment = dedupedComments.firstOrNull { it.id == targetId }
            val topLevelLookupId = targetComment?.parentCommentId ?: targetId
            val topIndex = topLevelComments.indexOfFirst { it.id == topLevelLookupId }
            if (topIndex > 0) {
                // Header (0) + ReflectionsHeader (1) + optional missing notice (0 when found)
                listState.scrollToItem(index = topIndex + 2)
                scrolledHighlightId = targetId
            } else if (topIndex == 0) {
                scrolledHighlightId = targetId
            }
        }
    }

    val shareEffectivePost: (Post) -> Unit = { targetPost ->
        PostShareHelper.sharePost(context, targetPost, uiState.communityContext?.name)
            .onFailure { onShowFeedback("Unable to open share sheet.") }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("post_detail_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Atmospheric VOID Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("post_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.primaryText
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.communityContext != null) {
                                uiState.communityContext.handle.uppercase()
                            } else {
                                "VOID // THREAD"
                            },
                            color = colors.mutedText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Echo & Reflections",
                            color = colors.primaryText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            modifier = Modifier.testTag("comments_screen_title")
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("post_detail_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh thread",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (effectivePost != null && !uiState.isPrivateRestricted) {
                        Box {
                            IconButton(
                                onClick = { isMenuExpanded = true },
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("post_detail_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Post actions",
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            VoidPostActionsDropdown(
                                expanded = isMenuExpanded,
                                post = effectivePost,
                                communityId = uiState.communityContext?.id,
                                onDismiss = { isMenuExpanded = false },
                                onShareClick = { shareEffectivePost(effectivePost) },
                                onFeedback = onShowFeedback,
                                onRequestHide = null
                            )
                        }
                    }
                }
            }

            // Refresh indicator
            AnimatedVisibility(
                visible = uiState.isRefreshing,
                enter = fadeIn(motion.fadeSpec()),
                exit = fadeOut(motion.fadeSpec()),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SingularityIndicator(size = 26.dp)
                }
            }

            // 2. Main Scrollable Post + Reflections Thread
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    uiState.isPrivateRestricted -> {
                        PrivateThreadAccessGate(
                            communityName = uiState.communityContext?.name ?: "Private Enclave",
                            onNavigateBack = onNavigateBack
                        )
                    }

                    uiState.isPostLoading && effectivePost == null -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            SingularityIndicator(size = 48.dp, modifier = Modifier.testTag("post_detail_loading"))
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Retrieving echo...",
                                color = colors.secondaryText,
                                fontSize = 13.5.sp
                            )
                        }
                    }

                    uiState.postErrorMessage != null && effectivePost == null -> {
                        PostDetailErrorState(
                            title = "Echo Unreachable",
                            message = uiState.postErrorMessage,
                            onRetry = onRetry,
                            onNavigateBack = onNavigateBack
                        )
                    }

                    effectivePost == null -> {
                        PostDetailErrorState(
                            title = "Echo Not Found",
                            message = "This echo may have moved or is no longer available.",
                            onRetry = onRetry,
                            onNavigateBack = onNavigateBack
                        )
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("post_detail_list")
                        ) {
                            // Unified Post Detail Header
                            item(key = "post_detail_header") {
                                PostDetailHeader(
                                    post = effectivePost,
                                    communityName = uiState.communityContext?.name,
                                    commentsCount = maxOf(effectivePost.commentCount, dedupedComments.size.toLong()),
                                    isLikeEnabled = !uiState.isLikeInFlight,
                                    onAuthorClick = { onAuthorClick(effectivePost.authorId) },
                                    onLikeClick = { onLikePost?.invoke(effectivePost) },
                                    onShareClick = { shareEffectivePost(effectivePost) }
                                )
                            }

                            // Thread section header
                            item(key = "reflections_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "REFLECTIONS (${dedupedComments.size})",
                                        color = colors.mutedText,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.5.sp
                                    )
                                    Text(
                                        text = "1-level replies",
                                        color = colors.mutedText,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            if (isHighlightMissing) {
                                item(key = "highlighted_comment_missing_notice") {
                                    GlassSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 4.dp)
                                            .testTag("highlighted_comment_missing_notice"),
                                        shape = RoundedCornerShape(14.dp),
                                        border = borders.subtle
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (uiState.hasMoreComments) {
                                                    "Target reflection is beyond the currently loaded replies."
                                                } else {
                                                    "Target reflection could not be found in this thread."
                                                },
                                                color = colors.secondaryText,
                                                fontSize = 12.5.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (uiState.hasMoreComments) {
                                                    TextButton(
                                                        onClick = onLoadMore,
                                                        modifier = Modifier
                                                            .sizeIn(minHeight = 48.dp)
                                                            .testTag("load_more_for_highlight_button")
                                                    ) {
                                                        Text("Load more", color = colors.accentBright, fontSize = 12.sp)
                                                    }
                                                }
                                                TextButton(
                                                    onClick = onDismissHighlight,
                                                    modifier = Modifier
                                                        .sizeIn(minHeight = 48.dp)
                                                        .testTag("dismiss_missing_highlight_button")
                                                ) {
                                                    Text("Dismiss", color = colors.secondaryText, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Comments body states
                            when {
                                uiState.isLoading && uiState.comments.isEmpty() -> {
                                    item(key = "comments_loading") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 32.dp)
                                                .testTag("comments_loading"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            SingularityIndicator(size = 34.dp)
                                        }
                                    }
                                }

                                uiState.errorMessage != null && uiState.comments.isEmpty() -> {
                                    item(key = "comments_error") {
                                        GlassSurface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            shape = shapes.card,
                                            border = borders.subtle
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(20.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = uiState.errorMessage,
                                                    color = colors.secondaryText,
                                                    fontSize = 13.sp,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.testTag("comments_error_text")
                                                )
                                                Spacer(modifier = Modifier.height(12.dp))
                                                OutlinedButton(
                                                    onClick = onRetry,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .sizeIn(minHeight = 48.dp)
                                                        .testTag("comments_retry_button")
                                                ) {
                                                    Text("Retry Reflections", color = colors.primaryText, fontSize = 13.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                topLevelComments.isEmpty() -> {
                                    item(key = "comments_empty") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp, vertical = 36.dp)
                                                .testTag("comments_empty_text"),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "No reflections yet",
                                                color = colors.primaryText,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Be the first to respond to this echo.",
                                                color = colors.secondaryText,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    items(topLevelComments, key = { it.id }) { comment ->
                                        val replies = repliesByParent[comment.id] ?: emptyList()
                                        CommentThreadBlock(
                                            comment = comment,
                                            replies = replies,
                                            highlightedCommentId = uiState.highlightedCommentId,
                                            onAuthorClick = onAuthorClick,
                                            onReplyClick = { onReplyToComment(comment) }
                                        )
                                    }

                                    if (uiState.hasMoreComments) {
                                        item(key = "load_more_comments") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                OutlinedButton(
                                                    onClick = onLoadMore,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .sizeIn(minHeight = 48.dp)
                                                        .testTag("load_more_comments_button")
                                                ) {
                                                    Text("Load more reflections", color = colors.primaryText, fontSize = 13.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Glass Feedback Banner
                if (uiState.feedbackMessage != null) {
                    VoidInteractionFeedbackPill(
                        message = uiState.feedbackMessage,
                        onDismiss = onClearFeedback,
                        testTag = "post_detail_feedback_banner",
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
            }

            // 3. Composer Input Dock (hidden only when private enclave is locked or post missing)
            if (effectivePost != null && !uiState.isPrivateRestricted) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    border = borders.subtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        // Reply target banner
                        if (uiState.replyingTo != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accent.copy(alpha = 0.14f))
                                    .border(
                                        BorderStroke(0.8.dp, colors.accentBright.copy(alpha = 0.35f)),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("reply_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Replying to ${uiState.replyingTo.authorDisplayName}",
                                        color = colors.primaryText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "1-level reply thread",
                                        color = colors.secondaryText,
                                        fontSize = 10.5.sp
                                    )
                                }
                                IconButton(
                                    onClick = onCancelReply,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("cancel_reply_button")
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Cancel reply",
                                        tint = colors.primaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Submit validation / server error feedback
                        if (uiState.submitError != null) {
                            Text(
                                text = uiState.submitError,
                                color = Color(0xFFE53935),
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("comment_error_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = uiState.inputText,
                                onValueChange = onInputTextChanged,
                                placeholder = {
                                    Text(
                                        text = if (uiState.replyingTo != null) "Write a reply..." else "Share a reflection...",
                                        color = colors.mutedText,
                                        fontSize = 14.sp
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("comment_input_field"),
                                enabled = !uiState.isSubmitting,
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = colors.primaryText,
                                    unfocusedTextColor = colors.primaryText,
                                    focusedBorderColor = colors.accentBright,
                                    unfocusedBorderColor = colors.borderSubtle,
                                    cursorColor = colors.accentBright
                                ),
                                shape = RoundedCornerShape(16.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            val canSubmit = uiState.inputText.isNotBlank() && !uiState.isSubmitting
                            IconButton(
                                onClick = onSubmitComment,
                                enabled = canSubmit,
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canSubmit) colors.accentBright else colors.borderSubtle.copy(alpha = 0.25f)
                                    )
                                    .testTag("send_comment_button")
                            ) {
                                if (uiState.isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = if (isDark) colors.background else Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = if (uiState.replyingTo != null) "Send reply" else "Send reflection",
                                        tint = if (canSubmit) {
                                            if (isDark) colors.background else Color.White
                                        } else {
                                            colors.mutedText
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (uiState.inputText.length > CommentValidator.MAX_COMMENT_LENGTH - 80) {
                            Text(
                                text = "${uiState.inputText.length}/${CommentValidator.MAX_COMMENT_LENGTH}",
                                color = if (uiState.inputText.length > CommentValidator.MAX_COMMENT_LENGTH) {
                                    Color(0xFFE53935)
                                } else {
                                    colors.mutedText
                                },
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .padding(top = 4.dp, end = 56.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostDetailHeader(
    post: Post,
    communityName: String?,
    commentsCount: Long,
    isLikeEnabled: Boolean,
    onAuthorClick: () -> Unit,
    onLikeClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val colors = VoidTheme.colors
    val isDark = colors.isDark

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("post_detail_header")
    ) {
        // Author Identity Row (>= 48.dp touch target)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onAuthorClick
                )
                .semantics {
                    role = Role.Button
                    contentDescription = "Open profile of ${post.authorDisplayName}"
                }
                .testTag("post_detail_author")
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                    .border(
                        BorderStroke(0.9.dp, colors.accentBright.copy(alpha = 0.45f)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (post.authorDisplayName.firstOrNull() ?: 'V').uppercase(),
                    color = colors.primaryText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = post.authorDisplayName,
                    color = colors.primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (!communityName.isNullOrBlank()) {
                    Text(
                        text = communityName,
                        color = colors.accentBright,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Full Post Content
        Text(
            text = post.content,
            color = colors.primaryText,
            fontSize = 17.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.testTag("post_detail_content")
        )

        // Preserved aspect-ratio media gallery + full-screen image viewer
        var fullscreenImagesState by remember { mutableStateOf<Pair<List<VoidMedia.Image>, Int>?>(null) }
        fullscreenImagesState?.let { (images, startIndex) ->
            VoidFullscreenImageViewer(
                images = images,
                initialIndex = startIndex,
                onDismiss = { fullscreenImagesState = null }
            )
        }

        val resolvedMedia = post.resolvedMedia
        if (resolvedMedia.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            VoidMediaGallery(
                media = resolvedMedia,
                postId = "detail_${post.id}",
                mode = VoidMediaPresentationMode.POST_DETAIL,
                onOpenFullscreenImage = { images, index ->
                    fullscreenImagesState = images to index
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Full Timestamp
        val formattedTime = remember(post.createdAt) {
            if (post.createdAt > 0L) {
                SimpleDateFormat("MMMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(post.createdAt))
            } else "Just now"
        }
        Text(
            text = formattedTime,
            color = colors.mutedText,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Live Action Bar (unified shared controls matching Feed & Community)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VoidLikeActionButton(
                isLiked = post.isLiked,
                likesCount = post.likesCount,
                enabled = isLikeEnabled,
                onClick = onLikeClick,
                iconSize = 20.dp,
                textSize = 13.5.sp,
                testTag = "post_detail_like_button",
                countTestTag = "post_detail_like_count"
            )

            VoidCommentCountControl(
                commentsCount = commentsCount,
                onClick = null,
                iconSize = 19.dp,
                textSize = 13.5.sp,
                countTestTag = "post_detail_comment_count"
            )

            VoidShareActionButton(
                onClick = onShareClick,
                iconSize = 19.dp,
                testTag = "post_detail_share_button"
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        HorizontalDivider(
            thickness = 0.6.dp,
            color = colors.borderSubtle.copy(alpha = 0.3f)
        )
    }
}

@Composable
private fun CommentThreadBlock(
    comment: Comment,
    replies: List<Comment>,
    highlightedCommentId: String?,
    onAuthorClick: (String) -> Unit,
    onReplyClick: () -> Unit
) {
    val colors = VoidTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        CommentNode(
            comment = comment,
            isReply = false,
            isHighlighted = comment.id == highlightedCommentId,
            onAuthorClick = { onAuthorClick(comment.authorId) },
            onReplyClick = onReplyClick
        )

        if (replies.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .padding(vertical = 4.dp)
                        .background(colors.accentBright.copy(alpha = 0.4f))
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    replies.forEach { reply ->
                        CommentNode(
                            comment = reply,
                            isReply = true,
                            isHighlighted = reply.id == highlightedCommentId,
                            onAuthorClick = { onAuthorClick(reply.authorId) },
                            onReplyClick = null
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(
            thickness = 0.4.dp,
            color = colors.borderSubtle.copy(alpha = 0.18f)
        )
    }
}

@Composable
private fun CommentNode(
    comment: Comment,
    isReply: Boolean,
    isHighlighted: Boolean,
    onAuthorClick: () -> Unit,
    onReplyClick: (() -> Unit)?
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val isDark = colors.isDark
    val timeText = remember(comment.createdAt) { formatRelativeCommentTime(comment.createdAt) }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isReply) "reply_item_${comment.id}" else "comment_item_${comment.id}"),
        shape = RoundedCornerShape(14.dp),
        border = if (isHighlighted) borders.accent else borders.subtle
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isHighlighted) {
                        Modifier.background(colors.accentContainer.copy(alpha = 0.22f))
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (isHighlighted) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.accentContainer)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag("highlighted_comment_badge_${comment.id}")
                ) {
                    Text(
                        text = "HIGHLIGHTED",
                        color = colors.accentBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp
                    )
                }
            }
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
                            indication = ripple(radius = 20.dp),
                            role = Role.Button,
                            onClick = onAuthorClick
                        )
                        .semantics {
                            role = Role.Button
                            contentDescription = "Profile of ${comment.authorDisplayName}"
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (comment.authorDisplayName.firstOrNull() ?: 'V').uppercase(),
                            color = colors.primaryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = comment.authorDisplayName,
                        color = colors.primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = timeText,
                    color = colors.mutedText,
                    fontSize = 11.sp
                )
            }

            Text(
                text = comment.content,
                color = colors.primaryText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            if (onReplyClick != null && !isReply) {
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(radius = 20.dp),
                            role = Role.Button,
                            onClick = onReplyClick
                        )
                        .testTag("reply_button_${comment.id}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Reply",
                        color = colors.accentBright,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivateThreadAccessGate(
    communityName: String,
    onNavigateBack: () -> Unit
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val shapes = VoidTheme.shapes

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("private_thread_gate"),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = shapes.card,
            border = borders.subtle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Restricted private community",
                    tint = colors.accentBright,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Private Enclave Access Required",
                    color = colors.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Join $communityName to view or reply to transmissions inside this enclave.",
                    color = colors.secondaryText,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onNavigateBack,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.sizeIn(minHeight = 48.dp)
                ) {
                    Text("Return", color = colors.primaryText)
                }
            }
        }
    }
}

@Composable
private fun PostDetailErrorState(
    title: String,
    message: String,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val colors = VoidTheme.colors
    val borders = VoidTheme.borders
    val shapes = VoidTheme.shapes

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("post_detail_error_state"),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = shapes.card,
            border = borders.subtle
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = colors.accentBright,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    color = colors.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = message,
                    color = colors.secondaryText,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onNavigateBack,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.sizeIn(minHeight = 48.dp)
                    ) {
                        Text("Back", color = colors.secondaryText)
                    }
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("post_detail_retry_button")
                    ) {
                        Text(
                            text = "Retry",
                            color = if (colors.isDark) colors.background else Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun formatRelativeCommentTime(timestamp: Long): String {
    if (timestamp <= 0L) return "Just now"
    val diff = System.currentTimeMillis() - timestamp
    return when {
        diff < 60_000L -> "Just now"
        diff < 3_600_000L -> "${diff / 60_000L}m"
        diff < 86_400_000L -> "${diff / 3_600_000L}h"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}
