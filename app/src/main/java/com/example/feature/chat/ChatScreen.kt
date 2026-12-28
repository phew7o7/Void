package com.example.feature.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.chat.components.MessagingPreferences
import com.example.feature.chat.components.VoidChatComposer
import com.example.feature.chat.components.VoidMessageBubble
import com.example.feature.profile.components.AvatarShape
import com.example.feature.profile.components.VoidAvatar

/**
 * VOID Chat Screen
 *
 * Direct transmission interface integrating:
 * - Fluid message stream with WhatsApp-inspired comfort
 * - Custom VOID message bubbles with directional asymmetry
 * - Subordinate delivery telemetry and optional presence
 * - Compact glass composer with strict accessibility
 * - Complete preservation of test tags and pagination
 */
@Composable
fun ChatScreen(
    uiState: ChatUiState,
    currentUserId: String?,
    onNavigateBack: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
    onLoadOlderMessages: () -> Unit,
    preferences: MessagingPreferences = MessagingPreferences(),
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark

    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val otherUserDisplayName = uiState.otherUser?.displayName ?: "Voyager"

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    // Trigger loading older messages when near top
    val shouldLoadOlder by remember {
        derivedStateOf {
            val firstVisible = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.index ?: 0
            firstVisible == 0 && uiState.hasOlderMessages && !uiState.isLoadingOlder && !uiState.isLoading
        }
    }

    LaunchedEffect(shouldLoadOlder) {
        if (shouldLoadOlder) {
            onLoadOlderMessages()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("chat_screen")
    ) {
        // 1. Top Glass App Bar
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
            border = borders.subtle
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Avatar with presence pip
                Box(contentAlignment = Alignment.BottomEnd) {
                    VoidAvatar(
                        displayName = otherUserDisplayName,
                        avatarShape = AvatarShape.HEXAGON,
                        size = 38.dp
                    )

                    if (preferences.showPresenceIndicator) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colors.accentBright)
                                .border(1.2.dp, if (isDark) colors.background else Color.White, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = otherUserDisplayName,
                        color = colors.primaryText,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.testTag("chat_title")
                    )

                    Text(
                        text = if (preferences.showPresenceIndicator) "Active in sector" else "Direct Transmission",
                        color = colors.mutedText,
                        fontSize = 11.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        // Error Banner
        AnimatedVisibility(
            visible = uiState.errorMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.errorMessage?.let { errorMsg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE53935).copy(alpha = 0.15f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("chat_error_banner")
                ) {
                    Text(
                        text = errorMsg,
                        color = Color(0xFFFF8A80),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // 2. Message History Viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                // Initial Loading
                uiState.isLoading && uiState.messages.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("chat_loading"),
                            color = colors.accentBright,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Opening transmission channel...",
                            color = colors.secondaryText,
                            fontSize = 12.5.sp
                        )
                    }
                }

                // Empty Conversation
                uiState.messages.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✦",
                                color = colors.accentBright,
                                fontSize = 24.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "No transmissions yet. Say hello!",
                            color = colors.secondaryText,
                            fontSize = 14.sp,
                            modifier = Modifier.testTag("chat_empty_prompt")
                        )
                    }
                }

                // Populated Messages Stream
                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Older messages loader indicator
                        if (uiState.isLoadingOlder) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.accentBright
                                    )
                                }
                            }
                        }

                        items(uiState.messages, key = { it.id }) { message ->
                            val isFromMe = message.senderId == currentUserId
                            VoidMessageBubble(
                                message = message,
                                isFromMe = isFromMe,
                                preferences = preferences
                            )
                        }
                    }
                }
            }
        }

        // 3. Compact Glass Composer
        VoidChatComposer(
            inputText = inputText,
            onInputChange = { inputText = it },
            onSend = {
                val toSend = inputText
                onSendMessage(toSend) {
                    inputText = ""
                }
            },
            isSending = uiState.isSending
        )
    }
}
