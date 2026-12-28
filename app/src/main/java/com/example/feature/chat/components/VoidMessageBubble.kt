package com.example.feature.chat.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.theme.LocalVoidColors
import com.example.domain.model.Message
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Reusable VOID Message Bubble Component
 *
 * WhatsApp-inspired usability elevated with VOID spatial aesthetics:
 * - Directional corner asymmetry
 * - Sender/Receiver visual and structural distinction
 * - Non-overwhelming glass depth and specular boundary
 * - Subordinate metadata with optional read receipts and timestamps
 */
@Composable
fun VoidMessageBubble(
    message: Message,
    isFromMe: Boolean,
    preferences: MessagingPreferences = MessagingPreferences(),
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val isDark = colors.isDark

    val alignment = if (isFromMe) Alignment.End else Alignment.Start

    // Directional asymmetric bubble shape
    val bubbleShape = remember(isFromMe, preferences.density) {
        val cornerRadius = if (preferences.density == ChatDensity.COMPACT) 14.dp else 18.dp
        val tightCorner = 4.dp
        if (isFromMe) {
            RoundedCornerShape(
                topStart = cornerRadius,
                topEnd = cornerRadius,
                bottomStart = cornerRadius,
                bottomEnd = tightCorner
            )
        } else {
            RoundedCornerShape(
                topStart = cornerRadius,
                topEnd = cornerRadius,
                bottomStart = tightCorner,
                bottomEnd = cornerRadius
            )
        }
    }

    // Palette calculation based on theme and sender
    val backgroundColor = remember(isFromMe, isDark, preferences.bubbleStyle) {
        when (preferences.bubbleStyle) {
            BubbleStyle.SOLID_ACCENT -> {
                if (isFromMe) colors.accent.copy(alpha = 0.35f) else if (isDark) Color(0xFF161A1D) else Color(0xFFEDF1F3)
            }
            BubbleStyle.MINIMAL -> {
                if (isFromMe) if (isDark) Color(0xFF1E2428) else Color(0xFFE2E7EA) else Color.Transparent
            }
            BubbleStyle.VOID_GLASS -> {
                if (isFromMe) {
                    if (isDark) Color(0xFF182226).copy(alpha = preferences.bubbleOpacity)
                    else Color(0xFFE0EAEF).copy(alpha = preferences.bubbleOpacity)
                } else {
                    if (isDark) Color(0xFF13171A).copy(alpha = preferences.bubbleOpacity)
                    else Color(0xFFF0F3F5).copy(alpha = preferences.bubbleOpacity)
                }
            }
        }
    }

    val borderStroke = remember(isFromMe, isDark) {
        if (isFromMe) {
            BorderStroke(1.dp, colors.accentBright.copy(alpha = if (isDark) 0.3f else 0.45f))
        } else {
            BorderStroke(0.8.dp, colors.borderSubtle.copy(alpha = if (isDark) 0.35f else 0.4f))
        }
    }

    val timeFormatted = remember(message.createdAt) {
        val format = SimpleDateFormat("HH:mm", Locale.getDefault())
        format.format(Date(message.createdAt))
    }

    val verticalPadding = if (preferences.density == ChatDensity.COMPACT) 8.dp else 10.dp
    val horizontalPadding = if (preferences.density == ChatDensity.COMPACT) 12.dp else 14.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("message_bubble_${message.id}"),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 64.dp, max = 300.dp)
                .clip(bubbleShape)
                .background(backgroundColor)
                .border(borderStroke, bubbleShape)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                .semantics {
                    contentDescription = if (isFromMe) {
                        "Message from you at $timeFormatted: ${message.content}"
                    } else {
                        "Message at $timeFormatted: ${message.content}"
                    }
                }
        ) {
            Column {
                // Message content
                Text(
                    text = message.content,
                    color = colors.primaryText,
                    fontSize = 14.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal
                )

                // Subordinate metadata footer (Timestamp & Read State)
                if (preferences.showTimestamps) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = timeFormatted,
                            color = colors.mutedText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )

                        if (isFromMe && preferences.showReadReceipts) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Delivered",
                                tint = colors.accentBright.copy(alpha = 0.75f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
