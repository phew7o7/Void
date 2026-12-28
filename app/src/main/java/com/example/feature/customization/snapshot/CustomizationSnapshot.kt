package com.example.feature.customization.snapshot

import androidx.compose.runtime.Immutable
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent
import com.example.data.settings.PrimaryEntryPoint
import com.example.data.settings.ThemeSettings
import org.json.JSONObject
import java.util.UUID

/**
 * Local customization snapshot encapsulating a user's visual identity setup.
 *
 * Strictly isolated: Contains ONLY visual and presentation preferences.
 * Does NOT contain account credentials, private messages, posts, communities,
 * Firebase tokens, or ARG progress.
 */
@Immutable
data class CustomizationSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val visualTheme: VisualTheme = VisualTheme.NIGHT_FOREST,
    val accentId: String = VoidAccent.Default.id,
    val motionLevel: MotionLevel = MotionLevel.NORMAL,
    val layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    val glassOpacity: Float = 1.0f,
    val borderIntensity: Float = 1.0f,
    val atmosphereIntensity: Float = 1.0f,
    val primaryEntryPoint: PrimaryEntryPoint = PrimaryEntryPoint.WORLD,
    val horrorLevel: HorrorLevel = HorrorLevel.NORMAL,
    val activeCustomThemeId: String? = null,
    val customThemeJson: String? = null
) {

    fun toThemeSettings(): ThemeSettings {
        return ThemeSettings(
            visualTheme = visualTheme,
            accent = VoidAccent.fromId(accentId),
            motionLevel = motionLevel,
            layoutDensity = layoutDensity,
            glassOpacity = glassOpacity,
            borderIntensity = borderIntensity,
            atmosphereIntensity = atmosphereIntensity,
            activeCustomThemeId = activeCustomThemeId,
            customThemeJson = customThemeJson
        )
    }

    fun toJson(): String {
        val json = JSONObject()
        json.put("id", id)
        json.put("name", name)
        json.put("description", description)
        json.put("createdAt", createdAt)
        json.put("visualTheme", visualTheme.name)
        json.put("accentId", accentId)
        json.put("motionLevel", motionLevel.name)
        json.put("layoutDensity", layoutDensity.name)
        json.put("glassOpacity", glassOpacity.toDouble())
        json.put("borderIntensity", borderIntensity.toDouble())
        json.put("atmosphereIntensity", atmosphereIntensity.toDouble())
        json.put("primaryEntryPoint", primaryEntryPoint.name)
        json.put("horrorLevel", horrorLevel.name)
        json.put("activeCustomThemeId", activeCustomThemeId ?: "")
        json.put("customThemeJson", customThemeJson ?: "")
        return json.toString()
    }

    companion object {
        fun fromJson(jsonStr: String): CustomizationSnapshot? {
            return try {
                val json = JSONObject(jsonStr)
                CustomizationSnapshot(
                    id = json.getString("id"),
                    name = json.getString("name"),
                    description = json.optString("description", ""),
                    createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                    visualTheme = VisualTheme.fromName(json.optString("visualTheme", VisualTheme.NIGHT_FOREST.name)),
                    accentId = json.optString("accentId", VoidAccent.Default.id),
                    motionLevel = try {
                        MotionLevel.valueOf(json.optString("motionLevel", MotionLevel.NORMAL.name))
                    } catch (e: Exception) {
                        MotionLevel.NORMAL
                    },
                    layoutDensity = try {
                        LayoutDensity.valueOf(json.optString("layoutDensity", LayoutDensity.BALANCED.name))
                    } catch (e: Exception) {
                        LayoutDensity.BALANCED
                    },
                    glassOpacity = json.optDouble("glassOpacity", 1.0).toFloat(),
                    borderIntensity = json.optDouble("borderIntensity", 1.0).toFloat(),
                    atmosphereIntensity = json.optDouble("atmosphereIntensity", 1.0).toFloat(),
                    primaryEntryPoint = try {
                        PrimaryEntryPoint.valueOf(json.optString("primaryEntryPoint", PrimaryEntryPoint.WORLD.name))
                    } catch (e: Exception) {
                        PrimaryEntryPoint.WORLD
                    },
                    horrorLevel = HorrorLevel.fromName(json.optString("horrorLevel", HorrorLevel.NORMAL.name)),
                    activeCustomThemeId = json.optString("activeCustomThemeId").takeIf { it.isNotBlank() },
                    customThemeJson = json.optString("customThemeJson").takeIf { it.isNotBlank() }
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}
