package com.example.feature.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.components.SingularityIndicator
import com.example.core.ui.components.VoidModuleTabRail
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.module.VoidModule
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.Post
import com.example.domain.model.StoryItem
import com.example.domain.model.UserStoryGroup
import com.example.feature.feed.components.VoidInteractionFeedbackPill
import com.example.feature.feed.components.VoidPostItem
import com.example.feature.feed.story.VoidStoryRow
import com.example.feature.feed.story.VoidStoryViewer
import kotlinx.coroutines.delay

/**
 * VOID Feed Screen
 *
 * Seamless, atmospheric stream connecting users to echoes in VOID.
 * Strictly adheres to visual hierarchy:
 * 1. CONTENT FIRST
 * 2. IDENTITY SECOND
 * 3. METADATA THIRD
 * Integrates environmental glass, dynamic module tab rail, and circular story orbits.
 */
@Composable
fun FeedScreen(
    uiState: FeedUiState,
    onCreatePostClick: () -> Unit,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onAuthorClick: (Post) -> Unit = {},
    onDeletePost: ((Post) -> Unit)? = null,
    onRefresh: () -> Unit = {},
    onStoryViewed: (StoryItem) -> Unit = {},
    onAddUserStory: (String) -> Unit = {},
    onMessagesClick: () -> Unit = {},
    tabRailModules: List<VoidModule> = emptyList(),
    onModuleSelected: (VoidModule) -> Unit = {},
    onShowFeedback: (String) -> Unit = {},
    onClearFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val motion = LocalVoidMotion.current
    val isDark = colors.isDark

    LaunchedEffect(uiState.feedbackMessage) {
        if (uiState.feedbackMessage != null) {
            delay(2600L)
            onClearFeedback()
        }
    }

    // Active Story Viewer State
    var activeStoryGroupIndex by remember { mutableStateOf<Int?>(null) }
    var isCreateStoryDialogOpen by remember { mutableStateOf(false) }
    var newStoryText by remember { mutableStateOf("") }

    // Dialog for quickly creating a user story
    if (isCreateStoryDialogOpen) {
        AlertDialog(
            onDismissRequest = { isCreateStoryDialogOpen = false },
            title = {
                Text(
                    text = "New Moment // Story",
                    color = colors.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Share a momentary reflection with your sphere:",
                        color = colors.secondaryText,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newStoryText,
                        onValueChange = { newStoryText = it },
                        placeholder = { Text("What is happening in your void?", color = colors.mutedText, fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_story_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.primaryText,
                            unfocusedTextColor = colors.primaryText,
                            focusedBorderColor = colors.accentBright,
                            unfocusedBorderColor = colors.borderSubtle
                        ),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newStoryText.isNotBlank()) {
                            onAddUserStory(newStoryText.trim())
                            newStoryText = ""
                            isCreateStoryDialogOpen = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Broadcast", color = if (isDark) colors.background else Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { isCreateStoryDialogOpen = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            },
            containerColor = colors.glassSurface,
            shape = RoundedCornerShape(18.dp)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("feed_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. VOID Atmospheric Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "VOID // STREAM",
                        color = colors.mutedText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Chronological Feed",
                        color = colors.primaryText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Manual refresh action
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("feed_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Feed",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Direct Messages Action
                    IconButton(
                        onClick = onMessagesClick,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("feed_messages_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Direct Messages",
                            tint = colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Create Post Action
                    IconButton(
                        onClick = onCreatePostClick,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("feed_create_post_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create New Post",
                            tint = colors.primaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // 2. Dynamic Module Tab Rail
            if (tabRailModules.isNotEmpty()) {
                VoidModuleTabRail(
                    modules = tabRailModules,
                    selectedModuleId = "feed",
                    onModuleSelected = onModuleSelected
                )
            }

            // 3. Orbital Stories Row
            VoidStoryRow(
                storyGroups = uiState.storyGroups,
                onStoryGroupClick = { group ->
                    val index = uiState.storyGroups.indexOfFirst { it.authorId == group.authorId }
                    if (index >= 0) {
                        activeStoryGroupIndex = index
                    }
                },
                onCreateStoryClick = {
                    isCreateStoryDialogOpen = true
                }
            )

            // Singularity Pull/Refreshing Indicator
            AnimatedVisibility(
                visible = uiState.isRefreshing,
                enter = fadeIn(motion.fadeSpec<Float>()),
                exit = fadeOut(motion.fadeSpec<Float>()),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SingularityIndicator(size = 32.dp)
                }
            }

            // 4. Stream Content Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    // Loading State: Uses VOID Singularity Language
                    uiState.isLoading && uiState.posts.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            SingularityIndicator(size = 56.dp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Attuning to the VOID stream...",
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }

                    // Error State: Branded & Actionable
                    uiState.errorMessage != null && uiState.posts.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = colors.primaryText,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Stream Connection Disturbed",
                                color = colors.primaryText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = uiState.errorMessage,
                                color = colors.secondaryText,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            OutlinedButton(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.sizeIn(minHeight = 48.dp)
                            ) {
                                Text("Re-attune Connection", color = colors.primaryText, fontSize = 12.5.sp)
                            }
                        }
                    }

                    // Empty State: Branded VOID Personality
                    uiState.posts.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            SingularityIndicator(size = 48.dp)

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "The Stream is Still",
                                color = colors.primaryText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "No echoes have rippled through this space yet. Speak your thoughts into the void.",
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Button(
                                onClick = onCreatePostClick,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.sizeIn(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = "Create First Echo",
                                    color = if (isDark) colors.background else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Real Feed Stream
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 4.dp, bottom = 104.dp)
                        ) {
                            items(
                                items = uiState.posts,
                                key = { it.id }
                            ) { post ->
                                VoidPostItem(
                                    post = post,
                                    onLikeClick = { onLikeClick(post) },
                                    onCommentClick = { onCommentClick(post) },
                                    onAuthorClick = { onAuthorClick(post) },
                                    onDeleteClick = if (onDeletePost != null) { { onDeletePost(post) } } else null,
                                    onCopyFeedback = onShowFeedback
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transient Glass Interaction Feedback Pill
        uiState.feedbackMessage?.let { feedback ->
            VoidInteractionFeedbackPill(
                message = feedback,
                onDismiss = onClearFeedback,
                testTag = "feed_feedback_banner",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 92.dp)
            )
        }

        // 5. Full-Screen Story Viewer Overlay
        activeStoryGroupIndex?.let { groupIndex ->
            VoidStoryViewer(
                storyGroups = uiState.storyGroups,
                initialGroupIndex = groupIndex,
                onStoryViewed = onStoryViewed,
                onDismiss = { activeStoryGroupIndex = null }
            )
        }
    }
}
