package com.example.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * VOID Semantic Color Scheme
 *
 * Centralizes all semantic tokens across VOID without scattering hardcoded hex values.
 * Strictly separates visual theme appearance from horror/anomalies.
 */
@Immutable
data class VoidColorScheme(
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val backgroundSecondary: Color = elevatedSurface,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val overlay: Color,
    val glassOverlay: Color = overlay,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val border: Color,
    val borderSubtle: Color,
    val borderHighlight: Color,
    val accent: Color,
    val accentBright: Color,
    val accentContainer: Color,
    val primaryAction: Color,
    val error: Color,
    val warning: Color,
    val success: Color,
    val environmentalTint: Color,
    val isDark: Boolean
) {
    /**
     * Converts the semantic VOID color scheme to a Material 3 ColorScheme
     * ensuring existing M3 composables throughout the app render harmoniously.
     */
    fun toMaterialColorScheme(): ColorScheme {
        return if (isDark) {
            darkColorScheme(
                primary = accentBright,
                onPrimary = if (isDark) NightForestPalette.Obsidian else Color.White,
                primaryContainer = surface,
                onPrimaryContainer = primaryText,
                secondary = accent,
                onSecondary = Color.White,
                secondaryContainer = elevatedSurface,
                onSecondaryContainer = primaryText,
                tertiary = NightForestPalette.MistBlue,
                onTertiary = Color.White,
                background = background,
                onBackground = primaryText,
                surface = surface,
                onSurface = primaryText,
                surfaceVariant = elevatedSurface,
                onSurfaceVariant = secondaryText,
                outline = border,
                outlineVariant = borderSubtle,
                error = error,
                onError = Color.White,
                errorContainer = error.copy(alpha = 0.2f),
                onErrorContainer = primaryText
            )
        } else {
            lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = SkyPalette.SkyElevated,
                onPrimaryContainer = primaryText,
                secondary = accentBright,
                onSecondary = Color.White,
                secondaryContainer = SkyPalette.SkyElevated,
                onSecondaryContainer = primaryText,
                tertiary = SkyPalette.DaylightCyan,
                onTertiary = Color.White,
                background = background,
                onBackground = primaryText,
                surface = surface,
                onSurface = primaryText,
                surfaceVariant = elevatedSurface,
                onSurfaceVariant = secondaryText,
                outline = border,
                outlineVariant = borderSubtle,
                error = error,
                onError = Color.White,
                errorContainer = error.copy(alpha = 0.15f),
                onErrorContainer = primaryText
            )
        }
    }
}

/**
 * Creates the default NIGHT FOREST color scheme.
 */
fun nightForestColorScheme(accent: VoidAccent = VoidAccent.Default): VoidColorScheme {
    val activeAccent = if (accent == VoidAccent.Default) NightForestPalette.DefaultAccent else accent.primary
    val activeAccentBright = if (accent == VoidAccent.Default) NightForestPalette.DefaultAccentBright else accent.bright
    val activeAccentContainer = if (accent == VoidAccent.Default) {
        NightForestPalette.DefaultAccent.copy(alpha = 0.16f)
    } else {
        if (accent.container != Color.Unspecified) accent.container else activeAccent.copy(alpha = 0.16f)
    }

    return VoidColorScheme(
        background = NightForestPalette.Obsidian,
        backgroundSecondary = NightForestPalette.SpruceElevated,
        surface = NightForestPalette.SpruceDark,
        elevatedSurface = NightForestPalette.SpruceElevated,
        glassSurface = NightForestPalette.GlassSurface,
        glassSurfaceElevated = NightForestPalette.GlassSurfaceElevated,
        glassOverlay = NightForestPalette.Overlay,
        primaryText = NightForestPalette.TextPrimary,
        secondaryText = NightForestPalette.TextSecondary,
        mutedText = NightForestPalette.TextMuted,
        border = NightForestPalette.BorderStandard,
        borderSubtle = NightForestPalette.BorderSubtle,
        borderHighlight = activeAccentBright.copy(alpha = 0.45f),
        accent = activeAccent,
        accentBright = activeAccentBright,
        accentContainer = activeAccentContainer,
        primaryAction = activeAccentBright,
        error = NightForestPalette.EmberRed,
        warning = NightForestPalette.ForestWarning,
        success = NightForestPalette.ForestSuccess,
        environmentalTint = NightForestPalette.EnvironmentalTint,
        overlay = NightForestPalette.Overlay,
        isDark = true
    )
}

/**
 * Creates the canonical SKY color scheme (light counterpart).
 */
fun skyColorScheme(accent: VoidAccent = VoidAccent.Default): VoidColorScheme {
    val activeAccent = if (accent == VoidAccent.Default) SkyPalette.SkyBlue else accent.primary
    val activeAccentBright = if (accent == VoidAccent.Default) SkyPalette.SkyBlueBright else accent.bright
    val activeAccentContainer = if (accent == VoidAccent.Default) {
        SkyPalette.SkyBlue.copy(alpha = 0.18f)
    } else {
        if (accent.container != Color.Unspecified) accent.container else activeAccent.copy(alpha = 0.18f)
    }

    return VoidColorScheme(
        background = SkyPalette.Alabaster,
        backgroundSecondary = SkyPalette.SkyElevated,
        surface = SkyPalette.CloudSurface,
        elevatedSurface = SkyPalette.SkyElevated,
        glassSurface = SkyPalette.GlassSurface,
        glassSurfaceElevated = SkyPalette.GlassSurfaceElevated,
        glassOverlay = SkyPalette.Overlay,
        primaryText = SkyPalette.TextPrimary,
        secondaryText = SkyPalette.TextSecondary,
        mutedText = SkyPalette.TextMuted,
        border = SkyPalette.BorderStandard,
        borderSubtle = SkyPalette.BorderSubtle,
        borderHighlight = activeAccentBright.copy(alpha = 0.5f),
        accent = activeAccent,
        accentBright = activeAccentBright,
        accentContainer = activeAccentContainer,
        primaryAction = activeAccent,
        error = SkyPalette.SunsetRed,
        warning = SkyPalette.SunlightAmber,
        success = SkyPalette.MeadowGreen,
        environmentalTint = SkyPalette.EnvironmentalTint,
        overlay = SkyPalette.Overlay,
        isDark = false
    )
}

val LocalVoidColors = staticCompositionLocalOf { nightForestColorScheme() }
