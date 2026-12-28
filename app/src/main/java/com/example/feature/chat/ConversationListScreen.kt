package com.example.feature.chat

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.Conversation
import com.example.feature.profile.components.AvatarShape
import com.example.feature.profile.components.VoidAvatar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * VOID Conversation List Screen
 *
 * Polished direct messaging hub combining:
 * - Geometric avatars with subtle presence telemetry
 * - Integrated live transmission search/filter
 * - Spatial glass list architecture with WhatsApp-inspired efficiency
 * - Complete accessibility and preserved test tag suite
 */
@Composable
fun ConversationListScreen(
    uiState: ConversationListUiState,
    currentUserId: String?,
    onNavigateBack: () -> Unit,
    onConversationClick: (Conversation) -> Unit,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark

    var searchQuery by remember { mutableStateOf("") }

    val filteredConversations = remember(uiState.conversations, searchQuery, currentUserId) {
        if (searchQuery.isBlank()) {
            uiState.conversations
        } else {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            uiState.conversations.filter { conv ->
                val other = conv.getOtherParticipantProfile(currentUserId)
                val nameMatch = other?.displayName?.lowercase(Locale.ROOT)?.contains(q) == true
                val msgMatch = conv.lastMessage?.lowercase(Locale.ROOT)?.contains(q) == true
                nameMatch || msgMatch
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("conversation_list_screen")
    ) {
        // 1. Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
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

            Spacer(modifier = Modifier.width(8.dp))

            Column {
                Text(
                    text = "VOID // SIGNALS",
                    color = colors.mutedText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp
                )
                Text(
                    text = "Direct Transmissions",
                    color = colors.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    modifier = Modifier.testTag("conversation_list_title")
                )
            }
        }

        // 2. Integrated Transmission Search Field
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter transmissions...", color = colors.mutedText, fontSize = 13.5.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = colors.mutedText,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText,
                    focusedBorderColor = colors.accentBright,
                    unfocusedBorderColor = colors.borderSubtle.copy(alpha = 0.5f),
                    focusedContainerColor = if (isDark) Color(0xFF14181A).copy(alpha = 0.7f) else Color(0xFFF0F3F5).copy(alpha = 0.7f),
                    unfocusedContainerColor = if (isDark) Color(0xFF14181A).copy(alpha = 0.4f) else Color(0xFFF0F3F5).copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_conversations_field")
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 3. Conversation List Stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                // Loading State
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("conversations_loading"),
                            color = colors.accentBright,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Attuning to active frequencies...",
                            color = colors.secondaryText,
                            fontSize = 12.5.sp
                        )
                    }
                }

                // Error State
                uiState.errorMessage != null && uiState.conversations.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            color = Color(0xFFFF8A80),
                            fontSize = 13.5.sp,
                            modifier = Modifier.testTag("error_message")
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .sizeIn(minHeight = 44.dp)
                                .testTag("retry_button")
                        ) {
                            Text("Re-attune Signals", color = if (isDark) colors.background else Color.White, fontSize = 12.5.sp)
                        }
                    }
                }

                // Empty State
                filteredConversations.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Email,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                                tint = colors.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (searchQuery.isNotEmpty()) "No matching transmissions found." else "No active transmissions yet.",
                            fontSize = 14.sp,
                            color = colors.secondaryText,
                            modifier = Modifier.testTag("empty_message")
                        )
                    }
                }

                // Populated List
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredConversations, key = { it.id }) { conversation ->
                            VoidConversationRow(
                                conversation = conversation,
                                currentUserId = currentUserId,
                                onClick = { onConversationClick(conversation) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Individual Conversation Row using VOID Spatial Glass styling.
 */
@Composable
fun VoidConversationRow(
    conversation: Conversation,
    currentUserId: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark

    val otherProfile = conversation.getOtherParticipantProfile(currentUserId)
    val displayName = otherProfile?.displayName ?: "Voyager"
    val timeFormatted = conversation.lastMessageAt?.let { formatTimestamp(it) } ?: ""

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("conversation_row_${conversation.id}"),
        shape = RoundedCornerShape(16.dp),
        border = borders.subtle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick
                )
                .semantics {
                    role = Role.Button
                    contentDescription = "Conversation with $displayName: ${conversation.lastMessage ?: "No messages"}"
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with subtle presence indicator
            Box(contentAlignment = Alignment.BottomEnd) {
                VoidAvatar(
                    displayName = displayName,
                    avatarShape = AvatarShape.HEXAGON,
                    size = 48.dp
                )

                // Optional presence telemetry pip
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(colors.accentBright)
                        .border(1.5.dp, if (isDark) colors.background else Color.White, CircleShape)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayName,
                        color = colors.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (timeFormatted.isNotEmpty()) {
                        Text(
                            text = timeFormatted,
                            color = colors.mutedText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = conversation.lastMessage ?: "No transmissions exchanged",
                    color = colors.secondaryText,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val format = if (diff < 24 * 60 * 60 * 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault())
    } else {
        SimpleDateFormat("MMM d", Locale.getDefault())
    }
    return format.format(Date(timestamp))
}
