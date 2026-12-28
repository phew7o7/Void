package com.example.feature.customization.model

/**
 * Categories within the VOID Customization Studio.
 */
enum class CustomizationCategory(
    val id: String,
    val displayName: String,
    val iconGlyph: String,
    val subtitle: String
) {
    APPEARANCE(
        "appearance",
        "Appearance",
        "◐",
        "Base environmental theme surfaces"
    ),
    ENVIRONMENT(
        "environment",
        "Environment",
        "☁",
        "Atmospheric mist, skylight, and motion depth"
    ),
    GLASS(
        "glass",
        "Glass",
        "◫",
        "Translucency, surface blur, and border intensity"
    ),
    COLOR(
        "color",
        "Accent Color",
        "◈",
        "Primary action and highlight attunement"
    ),
    TYPOGRAPHY(
        "typography",
        "Typography",
        "Aa",
        "Scale, readability, and text hierarchy"
    ),
    LAYOUT(
        "layout",
        "Layout Density",
        "▤",
        "Card spacing, padding, and screen density"
    ),
    NAVIGATION(
        "navigation",
        "Navigation",
        "⌖",
        "Primary launch destination and rail order"
    ),
    MOTION(
        "motion",
        "Motion",
        "〰",
        "Animation physics and reduced motion accessibility"
    ),
    ACCESSIBILITY(
        "accessibility",
        "Accessibility",
        "♿",
        "Contrast assurance, borders, and touch targets"
    ),
    HORROR(
        "horror",
        "Horror Layer",
        "✦",
        "Reality-layer anomalies (independent of theme)"
    );

    companion object {
        fun fromId(id: String?): CustomizationCategory {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: APPEARANCE
        }
    }
}
