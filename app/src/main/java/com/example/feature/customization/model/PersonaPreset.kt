package com.example.feature.customization.model

import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent

/**
 * Built-in Persona Presets for fast personalization attunement.
 *
 * These are non-destructive, reversible combinations of existing VOID settings.
 * They do NOT force horror effects unless explicitly chosen.
 */
enum class PersonaPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val visualTheme: VisualTheme,
    val accent: VoidAccent,
    val motionLevel: MotionLevel,
    val layoutDensity: LayoutDensity,
    val glassOpacity: Float,
    val borderIntensity: Float,
    val atmosphereIntensity: Float
) {
    CALM(
        id = "preset_calm",
        title = "Calm",
        subtitle = "Airy Sky daylight atmosphere, blue accent, restrained glass, balanced spacing.",
        visualTheme = VisualTheme.SKY,
        accent = VoidAccent.Blue,
        motionLevel = MotionLevel.NORMAL,
        layoutDensity = LayoutDensity.BALANCED,
        glassOpacity = 0.75f,
        borderIntensity = 0.85f,
        atmosphereIntensity = 0.8f
    ),
    VOID(
        id = "preset_void",
        title = "Void",
        subtitle = "Canonical obsidian night forest, spacious density, deep atmospheric glass.",
        visualTheme = VisualTheme.NIGHT_FOREST,
        accent = VoidAccent.Default,
        motionLevel = MotionLevel.NORMAL,
        layoutDensity = LayoutDensity.SPACIOUS,
        glassOpacity = 1.1f,
        borderIntensity = 1.15f,
        atmosphereIntensity = 1.2f
    ),
    MINIMAL(
        id = "preset_minimal",
        title = "Minimal",
        subtitle = "Restrained contrast, compact density, reduced motion, low glass opacity.",
        visualTheme = VisualTheme.NIGHT_FOREST,
        accent = VoidAccent.Default,
        motionLevel = MotionLevel.REDUCED,
        layoutDensity = LayoutDensity.COMPACT,
        glassOpacity = 0.55f,
        borderIntensity = 0.7f,
        atmosphereIntensity = 0.5f
    ),
    ARCHIVE(
        id = "preset_archive",
        title = "Archive",
        subtitle = "Curated archival amber glow, balanced layout, steady concentration.",
        visualTheme = VisualTheme.NIGHT_FOREST,
        accent = VoidAccent.Solar,
        motionLevel = MotionLevel.NORMAL,
        layoutDensity = LayoutDensity.BALANCED,
        glassOpacity = 0.9f,
        borderIntensity = 1.0f,
        atmosphereIntensity = 1.0f
    );

    companion object {
        fun fromId(id: String): PersonaPreset? = entries.firstOrNull { it.id == id }
    }
}
