package com.example.feature.customization.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.NightForestPalette
import com.example.core.ui.theme.SkyPalette
import com.example.core.ui.theme.VoidAccent
import com.example.core.ui.theme.VoidColorScheme
import org.json.JSONObject
import java.util.UUID

/**
 * Result of contrast verification for accessibility.
 */
data class ContrastCheckResult(
    val ratio: Float,
    val isWarning: Boolean,
    val description: String
)

/**
 * Architectural foundation for user-created and preset VOID themes.
 *
 * Encapsulates color palettes, surfaces, glass settings, density, and environmental backing
 * while flowing cleanly into VOID's semantic VoidColorScheme and Material 3 design tokens.
 */
@Immutable
data class VoidCustomTheme(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Personal Void",
    val description: String = "",
    val isCustom: Boolean = true,
    val environment: VisualTheme = VisualTheme.NIGHT_FOREST,
    val backgroundColorHex: String = "#070809",
    val surfaceColorHex: String = "#0E1012",
    val elevatedSurfaceColorHex: String = "#15181A",
    val primaryTextColorHex: String = "#F0F2F5",
    val secondaryTextColorHex: String = "#A0A6B0",
    val accentColorHex: String = "#8094A8",
    val borderColorHex: String = "#242830",
    val glassOpacity: Float = 0.8f,
    val glassBlur: Float = 1.0f,
    val borderIntensity: Float = 1.0f,
    val atmosphereIntensity: Float = 1.0f,
    val layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    val motionLevel: MotionLevel = MotionLevel.NORMAL,
    val typographyPreset: String = "DEFAULT",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {

    /**
     * Resolves this custom theme into a full VOID semantic color scheme.
     */
    fun toVoidColorScheme(): VoidColorScheme {
        val bg = parseHexColor(backgroundColorHex, NightForestPalette.Obsidian)
        val surf = parseHexColor(surfaceColorHex, NightForestPalette.SpruceDark)
        val elevSurf = parseHexColor(elevatedSurfaceColorHex, NightForestPalette.SpruceElevated)
        val primText = parseHexColor(primaryTextColorHex, NightForestPalette.TextPrimary)
        val secText = parseHexColor(secondaryTextColorHex, NightForestPalette.TextSecondary)
        val acc = parseHexColor(accentColorHex, NightForestPalette.DefaultAccent)
        val bord = parseHexColor(borderColorHex, NightForestPalette.BorderStandard)

        val isDarkTheme = calculateLuminance(bg) < 0.5f

        // Compute glass alpha derived from user opacity
        val baseGlassAlpha = (if (isDarkTheme) 0.80f else 0.85f) * glassOpacity.coerceIn(0.2f, 1.2f)
        val glassSurf = surf.copy(alpha = baseGlassAlpha.coerceIn(0.15f, 0.98f))
        val glassSurfElev = elevSurf.copy(alpha = (baseGlassAlpha + 0.05f).coerceIn(0.2f, 0.98f))

        return VoidColorScheme(
            background = bg,
            surface = surf,
            elevatedSurface = elevSurf,
            backgroundSecondary = elevSurf,
            glassSurface = glassSurf,
            glassSurfaceElevated = glassSurfElev,
            overlay = Color.Black.copy(alpha = 0.6f),
            glassOverlay = Color.Black.copy(alpha = 0.4f),
            primaryText = primText,
            secondaryText = secText,
            mutedText = secText.copy(alpha = 0.7f),
            border = bord,
            borderSubtle = bord.copy(alpha = 0.5f * borderIntensity.coerceIn(0.3f, 2.0f)),
            borderHighlight = acc.copy(alpha = 0.5f * borderIntensity.coerceIn(0.3f, 2.0f)),
            accent = acc,
            accentBright = acc,
            accentContainer = acc.copy(alpha = 0.18f),
            primaryAction = acc,
            error = if (isDarkTheme) NightForestPalette.EmberRed else SkyPalette.SunsetRed,
            warning = if (isDarkTheme) NightForestPalette.ForestWarning else SkyPalette.SunlightAmber,
            success = if (isDarkTheme) NightForestPalette.ForestSuccess else SkyPalette.MeadowGreen,
            environmentalTint = if (isDarkTheme) NightForestPalette.EnvironmentalTint else SkyPalette.EnvironmentalTint,
            isDark = isDarkTheme
        )
    }

    /**
     * Checks contrast ratio between Primary Text and Primary Surface according to WCAG 2.1 guidelines.
     */
    fun checkContrast(): ContrastCheckResult {
        val textLuminance = calculateLuminance(parseHexColor(primaryTextColorHex, Color.White))
        val surfaceLuminance = calculateLuminance(parseHexColor(surfaceColorHex, Color.Black))

        val lighter = maxOf(textLuminance, surfaceLuminance)
        val darker = minOf(textLuminance, surfaceLuminance)
        val ratio = (lighter + 0.05f) / (darker + 0.05f)

        return if (ratio < 3.0f) {
            ContrastCheckResult(
                ratio = ratio,
                isWarning = true,
                description = "Low contrast (${String.format("%.1f", ratio)}:1) between Primary Text and Surface. Recommended minimum is 4.5:1."
            )
        } else {
            ContrastCheckResult(
                ratio = ratio,
                isWarning = false,
                description = "Good contrast ratio (${String.format("%.1f", ratio)}:1)."
            )
        }
    }

    /**
     * Serializes this custom theme to a JSON string for robust local persistence.
     */
    fun toJson(): String {
        val json = JSONObject()
        json.put("id", id)
        json.put("name", name)
        json.put("description", description)
        json.put("isCustom", isCustom)
        json.put("environment", environment.name)
        json.put("backgroundColorHex", backgroundColorHex)
        json.put("surfaceColorHex", surfaceColorHex)
        json.put("elevatedSurfaceColorHex", elevatedSurfaceColorHex)
        json.put("primaryTextColorHex", primaryTextColorHex)
        json.put("secondaryTextColorHex", secondaryTextColorHex)
        json.put("accentColorHex", accentColorHex)
        json.put("borderColorHex", borderColorHex)
        json.put("glassOpacity", glassOpacity.toDouble())
        json.put("glassBlur", glassBlur.toDouble())
        json.put("borderIntensity", borderIntensity.toDouble())
        json.put("atmosphereIntensity", atmosphereIntensity.toDouble())
        json.put("layoutDensity", layoutDensity.name)
        json.put("motionLevel", motionLevel.name)
        json.put("typographyPreset", typographyPreset)
        json.put("createdAt", createdAt)
        json.put("updatedAt", updatedAt)
        return json.toString()
    }

    companion object {
        val CANONICAL_NIGHT_FOREST = VoidCustomTheme(
            id = "canonical_night_forest",
            name = "Night Forest",
            description = "Deep nocturnal obsidian, spruce mist, and dark smoked glass.",
            isCustom = false,
            environment = VisualTheme.NIGHT_FOREST,
            backgroundColorHex = "#070809",
            surfaceColorHex = "#0E1012",
            elevatedSurfaceColorHex = "#15181A",
            primaryTextColorHex = "#F0F2F5",
            secondaryTextColorHex = "#A0A6B0",
            accentColorHex = "#8094A8",
            borderColorHex = "#242830",
            glassOpacity = 0.8f,
            glassBlur = 1.0f,
            borderIntensity = 1.0f,
            atmosphereIntensity = 1.0f,
            layoutDensity = LayoutDensity.BALANCED,
            motionLevel = MotionLevel.NORMAL
        )

        val CANONICAL_SKY = VoidCustomTheme(
            id = "canonical_sky",
            name = "Sky",
            description = "Airy alabaster daylight, soft atmospheric skylight, and translucent glass.",
            isCustom = false,
            environment = VisualTheme.SKY,
            backgroundColorHex = "#F5F7FA",
            surfaceColorHex = "#FFFFFF",
            elevatedSurfaceColorHex = "#E8EDF2",
            primaryTextColorHex = "#14171A",
            secondaryTextColorHex = "#4A5260",
            accentColorHex = "#2B7BB9",
            borderColorHex = "#D0D7DE",
            glassOpacity = 0.85f,
            glassBlur = 1.0f,
            borderIntensity = 1.0f,
            atmosphereIntensity = 1.0f,
            layoutDensity = LayoutDensity.BALANCED,
            motionLevel = MotionLevel.NORMAL
        )

        val PRESETS = listOf(CANONICAL_NIGHT_FOREST, CANONICAL_SKY)

        fun fromJson(jsonStr: String): VoidCustomTheme? {
            return try {
                val json = JSONObject(jsonStr)
                VoidCustomTheme(
                    id = json.getString("id"),
                    name = json.getString("name"),
                    description = json.optString("description", ""),
                    isCustom = json.optBoolean("isCustom", true),
                    environment = VisualTheme.fromName(json.optString("environment", VisualTheme.NIGHT_FOREST.name)),
                    backgroundColorHex = json.optString("backgroundColorHex", "#070809"),
                    surfaceColorHex = json.optString("surfaceColorHex", "#0E1012"),
                    elevatedSurfaceColorHex = json.optString("elevatedSurfaceColorHex", "#15181A"),
                    primaryTextColorHex = json.optString("primaryTextColorHex", "#F0F2F5"),
                    secondaryTextColorHex = json.optString("secondaryTextColorHex", "#A0A6B0"),
                    accentColorHex = json.optString("accentColorHex", "#8094A8"),
                    borderColorHex = json.optString("borderColorHex", "#242830"),
                    glassOpacity = json.optDouble("glassOpacity", 0.8).toFloat(),
                    glassBlur = json.optDouble("glassBlur", 1.0).toFloat(),
                    borderIntensity = json.optDouble("borderIntensity", 1.0).toFloat(),
                    atmosphereIntensity = json.optDouble("atmosphereIntensity", 1.0).toFloat(),
                    layoutDensity = try {
                        LayoutDensity.valueOf(json.optString("layoutDensity", LayoutDensity.BALANCED.name))
                    } catch (e: Exception) {
                        LayoutDensity.BALANCED
                    },
                    motionLevel = try {
                        MotionLevel.valueOf(json.optString("motionLevel", MotionLevel.NORMAL.name))
                    } catch (e: Exception) {
                        MotionLevel.NORMAL
                    },
                    typographyPreset = json.optString("typographyPreset", "DEFAULT"),
                    createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = json.optLong("updatedAt", System.currentTimeMillis())
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

/**
 * Parses a hex string safely into a Compose Color with fallback.
 */
fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val cleanHex = hex.trim().removePrefix("#")
        when (cleanHex.length) {
            6 -> {
                val r = cleanHex.substring(0, 2).toInt(16)
                val g = cleanHex.substring(2, 4).toInt(16)
                val b = cleanHex.substring(4, 6).toInt(16)
                Color(r, g, b)
            }
            8 -> {
                val a = cleanHex.substring(0, 2).toInt(16)
                val r = cleanHex.substring(2, 4).toInt(16)
                val g = cleanHex.substring(4, 6).toInt(16)
                val b = cleanHex.substring(6, 8).toInt(16)
                Color(r, g, b, a)
            }
            else -> fallback
        }
    } catch (e: Exception) {
        fallback
    }
}

/**
 * Converts a Compose Color into standard hex string format "#RRGGBB".
 */
fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

/**
 * Calculates relative luminance according to WCAG 2.1.
 */
fun calculateLuminance(color: Color): Float {
    fun componentLuminance(c: Float): Float {
        return if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055) / 1.055), 2.4).toFloat()
    }
    return 0.2126f * componentLuminance(color.red) +
            0.7152f * componentLuminance(color.green) +
            0.0722f * componentLuminance(color.blue)
}
