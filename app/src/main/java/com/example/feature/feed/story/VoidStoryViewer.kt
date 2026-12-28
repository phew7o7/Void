package com.example.feature.feed.story

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.core.ui.components.SingularityIndicator
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.media.VoidMediaErrorFallback
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.StoryItem
import com.example.domain.model.UserStoryGroup
import kotlinx.coroutines.delay

/**
 * VOID Full-Screen Story Viewer
 *
 * Immersive, atmospheric story experience respecting VOID spatial philosophy.
 * Features progress segments, gesture zones (tap next/prev, hold to pause),
 * text/media presentation, reply affordance, and motion compliance.
 */
@Composable
fun VoidStoryViewer(
    storyGroups: List<UserStoryGroup>,
    initialGroupIndex: Int,
    onStoryViewed: (StoryItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (storyGroups.isEmpty() || initialGroupIndex !in storyGroups.indices) {
        onDismiss()
        return
    }

    val colors = LocalVoidColors.current
    val motion = LocalVoidMotion.current

    var currentGroupIndex by remember { mutableIntStateOf(initialGroupIndex) }
    var currentStoryIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var isMediaBlockingTimer by remember { mutableStateOf(false) }
    var mediaLoadError by remember { mutableStateOf(false) }
    var mediaRetryNonce by remember { mutableIntStateOf(0) }
    var replyText by remember { mutableStateOf("") }
    var storyProgress by remember { mutableFloatStateOf(0f) }

    BackHandler(onBack = onDismiss)

    val currentGroup = storyGroups.getOrNull(currentGroupIndex) ?: run {
        onDismiss()
        return
    }

    val currentStory = currentGroup.stories.getOrNull(currentStoryIndex) ?: run {
        onDismiss()
        return
    }

    // Mark current story as viewed
    LaunchedEffect(currentStory.id) {
        onStoryViewed(currentStory)
        storyProgress = 0f
        mediaLoadError = false
        isMediaBlockingTimer = !currentStory.mediaUrl.isNullOrBlank()
    }

    // Auto-advance timer (5 seconds per story, paused while holding or loading/errored)
    LaunchedEffect(currentStory.id, isPaused, isMediaBlockingTimer) {
        if (isPaused || isMediaBlockingTimer) return@LaunchedEffect
        val stepMs = 50L
        val totalMs = 5000L
        val increment = stepMs.toFloat() / totalMs.toFloat()

        while (storyProgress < 1f) {
            delay(stepMs)
            if (!isPaused && !isMediaBlockingTimer) {
                storyProgress = (storyProgress + increment).coerceAtMost(1f)
            }
        }

        // Advance to next story or group
        if (currentStoryIndex < currentGroup.stories.lastIndex) {
            currentStoryIndex++
            storyProgress = 0f
        } else if (currentGroupIndex < storyGroups.lastIndex) {
            currentGroupIndex++
            currentStoryIndex = 0
            storyProgress = 0f
        } else {
            onDismiss()
        }
    }

    val enterTransition = when (motion.level) {
        MotionLevel.OFF -> fadeIn(motion.fadeSpec<Float>())
        else -> fadeIn(motion.fadeSpec<Float>()) + scaleIn(initialScale = 0.95f)
    }

    val exitTransition = when (motion.level) {
        MotionLevel.OFF -> fadeOut(motion.fadeSpec<Float>())
        else -> fadeOut(motion.fadeSpec<Float>()) + scaleOut(targetScale = 0.95f)
    }

    AnimatedVisibility(
        visible = true,
        enter = enterTransition,
        exit = exitTransition,
        modifier = modifier
            .fillMaxSize()
            .testTag("void_story_viewer")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Background Content (Media or Atmospheric Text Canvas)
            if (!currentStory.mediaUrl.isNullOrBlank()) {
                val context = LocalContext.current
                val storyImageRequest = remember(currentStory.mediaUrl, mediaRetryNonce) {
                    ImageRequest.Builder(context)
                        .data(currentStory.mediaUrl)
                        .size(Size.ORIGINAL)
                        .setParameter("retry_nonce", mediaRetryNonce, memoryCacheKey = null)
                        .build()
                }
                SubcomposeAsyncImage(
                    model = storyImageRequest,
                    contentDescription = currentStory.text.ifBlank { "Story image from ${currentGroup.authorDisplayName}" },
                    contentScale = ContentScale.Fit,
                    onLoading = {
                        mediaLoadError = false
                        isMediaBlockingTimer = true
                    },
                    onSuccess = {
                        mediaLoadError = false
                        isMediaBlockingTimer = false
                    },
                    onError = {
                        mediaLoadError = true
                        isMediaBlockingTimer = true
                    },
                    loading = {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            SingularityIndicator(size = 38.dp)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Expressive atmospheric text story backdrop
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = 0.45f),
                                    Color(0xFF0A0F12),
                                    Color.Black
                                )
                            )
                        )
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentStory.text,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 34.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Optional text caption overlay if media story has text
            if (!currentStory.mediaUrl.isNullOrBlank() && currentStory.text.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 80.dp)
                ) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = currentStory.text,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Gesture Tap Zones (Left 30% = prev, Right 70% = next, Press & Hold = pause)
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.3f)
                        .fillMaxSize()
                        .pointerInput(currentStory.id) {
                            detectTapGestures(
                                onPress = {
                                    isPaused = true
                                    tryAwaitRelease()
                                    isPaused = false
                                },
                                onTap = {
                                    if (currentStoryIndex > 0) {
                                        currentStoryIndex--
                                        storyProgress = 0f
                                    } else if (currentGroupIndex > 0) {
                                        currentGroupIndex--
                                        currentStoryIndex = (storyGroups[currentGroupIndex].stories.size - 1).coerceAtLeast(0)
                                        storyProgress = 0f
                                    }
                                }
                            )
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Previous story"
                        }
                )

                Box(
                    modifier = Modifier
                        .weight(0.7f)
                        .fillMaxSize()
                        .pointerInput(currentStory.id) {
                            detectTapGestures(
                                onPress = {
                                    isPaused = true
                                    tryAwaitRelease()
                                    isPaused = false
                                },
                                onTap = {
                                    if (currentStoryIndex < currentGroup.stories.lastIndex) {
                                        currentStoryIndex++
                                        storyProgress = 0f
                                    } else if (currentGroupIndex < storyGroups.lastIndex) {
                                        currentGroupIndex++
                                        currentStoryIndex = 0
                                        storyProgress = 0f
                                    } else {
                                        onDismiss()
                                    }
                                }
                            )
                        }
                        .semantics {
                            role = Role.Button
                            contentDescription = "Next story"
                        }
                )
            }

            if (mediaLoadError && !currentStory.mediaUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    VoidMediaErrorFallback(
                        message = "Failed to load story media",
                        compact = false,
                        onRetry = {
                            mediaLoadError = false
                            isMediaBlockingTimer = true
                            mediaRetryNonce++
                        },
                        retryTag = "story_media_retry_button"
                    )
                }
            }

            // Top Header Overlay: Segmented Progress & Author Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Segmented Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    currentGroup.stories.forEachIndexed { index, _ ->
                        val segmentProgress = when {
                            index < currentStoryIndex -> 1f
                            index == currentStoryIndex -> storyProgress
                            else -> 0f
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(segmentProgress)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Author Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Avatar orb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (currentGroup.authorDisplayName.firstOrNull() ?: 'V').uppercase(),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = currentGroup.authorDisplayName,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "moment in VOID",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 10.sp
                            )
                        }
                    }

                    // Close Button
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("story_viewer_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Story Viewer",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom Reply Bar Overlay
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = {
                            Text(
                                text = "Echo to ${currentGroup.authorDisplayName}...",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 13.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
                            focusedBorderColor = Color.White.copy(alpha = 0.4f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_reply_input"),
                        singleLine = true
                    )

                    IconButton(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                replyText = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .testTag("story_reply_send")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Send Story Echo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
