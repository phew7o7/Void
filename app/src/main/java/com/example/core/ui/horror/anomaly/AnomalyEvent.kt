package com.example.core.ui.horror.anomaly

import androidx.compose.runtime.Immutable
import com.example.core.ui.horror.HorrorEffect
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.discovery.LoreFragment

/**
 * Structured representation of an individual anomaly event in VOID.
 */
@Immutable
data class AnomalyEvent(
    val id: String,
    val title: String,
    val minimumLevel: HorrorLevel,
    val rarity: Float = 1.0f, // 1.0f = guaranteed when level and cooldown met
    val cooldownMs: Long = 30_000L,
    val effect: HorrorEffect,
    val lorePayload: LoreFragment? = null,
    val discoveryId: String? = null,
    val enabled: Boolean = true,
    val triggerMatcher: (HorrorTrigger) -> Boolean
)
