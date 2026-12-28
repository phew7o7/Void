package com.example.core.ui.horror

import androidx.compose.runtime.Immutable

/**
 * Extensible trigger model for the horror and reality-layer engine.
 * Allows the engine to deterministically evaluate whether an anomaly
 * should manifest in response to user actions or environmental contexts.
 */
@Immutable
sealed interface HorrorTrigger {
    data class OnScreenEnter(val route: String) : HorrorTrigger
    data class OnNavigation(val fromRoute: String, val toRoute: String) : HorrorTrigger
    data class OnScroll(val offset: Float) : HorrorTrigger
    object OnRefresh : HorrorTrigger
    data class OnMessageOpen(val conversationId: String) : HorrorTrigger
    data class OnProfileOpen(val targetUserId: String) : HorrorTrigger
    data class OnCommunityOpen(val communityId: String) : HorrorTrigger
    object OnCharacterView : HorrorTrigger
    data class OnThemeChange(val visualThemeName: String) : HorrorTrigger
    data class OnTimeContext(val hourOfDay: Int) : HorrorTrigger
    data class RandomizedEnvironmental(val rate: Float, val evaluationSeed: Long) : HorrorTrigger
    data class LoreDiscovery(val fragmentId: String) : HorrorTrigger
}
