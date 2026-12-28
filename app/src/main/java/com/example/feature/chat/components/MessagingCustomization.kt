package com.example.feature.chat.components

import androidx.compose.runtime.Immutable

enum class BubbleStyle {
    VOID_GLASS,
    SOLID_ACCENT,
    MINIMAL
}

enum class ChatDensity {
    COMFORTABLE,
    COMPACT
}

/**
 * Encapsulates user messaging preferences.
 * Designed so that future settings screens and horror-level overrides
 * can cleanly adjust messaging presentation without altering the core chat pipeline.
 */
@Immutable
data class MessagingPreferences(
    val bubbleStyle: BubbleStyle = BubbleStyle.VOID_GLASS,
    val density: ChatDensity = ChatDensity.COMFORTABLE,
    val showTimestamps: Boolean = true,
    val showReadReceipts: Boolean = true,
    val showPresenceIndicator: Boolean = true,
    val bubbleOpacity: Float = 0.85f,
    val horrorDistortionLevel: Int = 0 // Level 0: pristine normal communication
)
