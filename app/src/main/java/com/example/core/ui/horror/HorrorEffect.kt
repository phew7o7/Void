package com.example.core.ui.horror

import androidx.compose.runtime.Immutable

/**
 * Categorical grouping for anomaly effects across VOID.
 */
enum class HorrorEffectCategory {
    ENVIRONMENTAL,
    TYPOGRAPHY,
    MOTION,
    NAVIGATION,
    NOTIFICATION,
    LOADING,
    CHARACTER,
    CONTENT,
    LORE,
    INTERACTION
}

/**
 * Base sealed representation of all horror and reality-layer effects.
 * Every effect declares its minimum required [HorrorLevel] and category.
 */
@Immutable
sealed interface HorrorEffect {
    val id: String
    val category: HorrorEffectCategory
    val minimumLevel: HorrorLevel

    /**
     * Atmospheric Environmental Modifiers
     */
    data class EnvironmentalModifier(
        override val id: String,
        override val minimumLevel: HorrorLevel,
        val mistDensityMultiplier: Float = 1.0f,
        val atmosphericShimmer: Float = 0.0f,
        val moonHueShift: Float = 0.0f,
        val cloudDriftMultiplier: Float = 1.0f
    ) : HorrorEffect {
        override val category: HorrorEffectCategory = HorrorEffectCategory.ENVIRONMENTAL
    }

    /**
     * Typography & Text Wording Effects
     */
    data class TypographyModifier(
        override val id: String,
        override val minimumLevel: HorrorLevel,
        val contextKey: String,
        val alternativePhrase: String,
        val glitchProbability: Float = 0.0f
    ) : HorrorEffect {
        override val category: HorrorEffectCategory = HorrorEffectCategory.TYPOGRAPHY
    }

    /**
     * Temporal Motion & Animation Modulation
     */
    data class MotionModifier(
        override val id: String,
        override val minimumLevel: HorrorLevel,
        val microJitterAmplitude: Float = 0.0f,
        val transitionStallMs: Long = 0L
    ) : HorrorEffect {
        override val category: HorrorEffectCategory = HorrorEffectCategory.MOTION
    }

    /**
     * Non-destructive Loading State Variations
     */
    data class LoadingModifier(
        override val id: String,
        override val minimumLevel: HorrorLevel,
        val customLoadingPhrase: String,
        val pulseRateMultiplier: Float = 1.0f
    ) : HorrorEffect {
        override val category: HorrorEffectCategory = HorrorEffectCategory.LOADING
    }

    /**
     * Subtle Character & Vessel Presentation Anomalies
     */
    data class CharacterModifier(
        override val id: String,
        override val minimumLevel: HorrorLevel,
        val eyeFlickerRate: Float = 0.0f,
        val auraDistortion: Float = 0.0f
    ) : HorrorEffect {
        override val category: HorrorEffectCategory = HorrorEffectCategory.CHARACTER
    }

    /**
     * Contextual ARG & Narrative Lore Fragments
     */
    data class LoreFragment(
        override val id: String,
        override val minimumLevel: HorrorLevel,
        val title: String,
        val textSnippet: String,
        val sectorOrigin: String
    ) : HorrorEffect {
        override val category: HorrorEffectCategory = HorrorEffectCategory.LORE
    }
}
