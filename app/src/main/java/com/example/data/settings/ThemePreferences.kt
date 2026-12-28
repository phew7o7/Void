package com.example.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persisted VOID Theme Settings State
 */
data class ThemeSettings(
    val visualTheme: VisualTheme = VisualTheme.NIGHT_FOREST,
    val accent: VoidAccent = VoidAccent.Default,
    val motionLevel: MotionLevel = MotionLevel.NORMAL,
    val layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    val glassOpacity: Float = 1.0f,
    val borderIntensity: Float = 1.0f,
    val atmosphereIntensity: Float = 1.0f,
    val activeCustomThemeId: String? = null,
    val customThemeJson: String? = null
)

/**
 * Lightweight local persistence for VOID theme settings using SharedPreferences.
 * Avoids heavy database requirements while providing instantaneous, synchronous cold-start
 * reads and reactive StateFlow updates across the application.
 */
class ThemePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeState = MutableStateFlow(loadSettings())
    val themeState: StateFlow<ThemeSettings> = _themeState.asStateFlow()

    private fun loadSettings(): ThemeSettings {
        val themeName = prefs.getString(KEY_VISUAL_THEME, VisualTheme.NIGHT_FOREST.name)
        val visualTheme = VisualTheme.fromName(themeName)

        val accentId = prefs.getString(KEY_ACCENT_ID, VoidAccent.Default.id)
        val accent = VoidAccent.fromId(accentId)

        val motionName = prefs.getString(KEY_MOTION_LEVEL, MotionLevel.NORMAL.name)
        val motionLevel = try {
            MotionLevel.valueOf(motionName ?: MotionLevel.NORMAL.name)
        } catch (e: Exception) {
            MotionLevel.NORMAL
        }

        val densityName = prefs.getString(KEY_LAYOUT_DENSITY, LayoutDensity.BALANCED.name)
        val layoutDensity = try {
            LayoutDensity.valueOf(densityName ?: LayoutDensity.BALANCED.name)
        } catch (e: Exception) {
            LayoutDensity.BALANCED
        }

        val glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 1.0f)
        val borderIntensity = prefs.getFloat(KEY_BORDER_INTENSITY, 1.0f)
        val atmosphereIntensity = prefs.getFloat(KEY_ATMOSPHERE_INTENSITY, 1.0f)
        val activeCustomThemeId = prefs.getString(KEY_ACTIVE_CUSTOM_THEME_ID, null)
        val customThemeJson = prefs.getString(KEY_CUSTOM_THEME_JSON, null)

        return ThemeSettings(
            visualTheme = visualTheme,
            accent = accent,
            motionLevel = motionLevel,
            layoutDensity = layoutDensity,
            glassOpacity = glassOpacity,
            borderIntensity = borderIntensity,
            atmosphereIntensity = atmosphereIntensity,
            activeCustomThemeId = activeCustomThemeId,
            customThemeJson = customThemeJson
        )
    }

    var visualTheme: VisualTheme
        get() = _themeState.value.visualTheme
        set(value) {
            prefs.edit().putString(KEY_VISUAL_THEME, value.name).apply()
            _themeState.value = _themeState.value.copy(visualTheme = value)
        }

    var accent: VoidAccent
        get() = _themeState.value.accent
        set(value) {
            prefs.edit().putString(KEY_ACCENT_ID, value.id).apply()
            _themeState.value = _themeState.value.copy(accent = value)
        }

    var motionLevel: MotionLevel
        get() = _themeState.value.motionLevel
        set(value) {
            prefs.edit().putString(KEY_MOTION_LEVEL, value.name).apply()
            _themeState.value = _themeState.value.copy(motionLevel = value)
        }

    var layoutDensity: LayoutDensity
        get() = _themeState.value.layoutDensity
        set(value) {
            prefs.edit().putString(KEY_LAYOUT_DENSITY, value.name).apply()
            _themeState.value = _themeState.value.copy(layoutDensity = value)
        }

    var glassOpacity: Float
        get() = _themeState.value.glassOpacity
        set(value) {
            prefs.edit().putFloat(KEY_GLASS_OPACITY, value).apply()
            _themeState.value = _themeState.value.copy(glassOpacity = value)
        }

    var borderIntensity: Float
        get() = _themeState.value.borderIntensity
        set(value) {
            prefs.edit().putFloat(KEY_BORDER_INTENSITY, value).apply()
            _themeState.value = _themeState.value.copy(borderIntensity = value)
        }

    var atmosphereIntensity: Float
        get() = _themeState.value.atmosphereIntensity
        set(value) {
            prefs.edit().putFloat(KEY_ATMOSPHERE_INTENSITY, value).apply()
            _themeState.value = _themeState.value.copy(atmosphereIntensity = value)
        }

    var activeCustomThemeId: String?
        get() = _themeState.value.activeCustomThemeId
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_CUSTOM_THEME_ID, value).apply()
            _themeState.value = _themeState.value.copy(activeCustomThemeId = value)
        }

    var customThemeJson: String?
        get() = _themeState.value.customThemeJson
        set(value) {
            prefs.edit().putString(KEY_CUSTOM_THEME_JSON, value).apply()
            _themeState.value = _themeState.value.copy(customThemeJson = value)
        }

    fun updateAll(settings: ThemeSettings) {
        prefs.edit()
            .putString(KEY_VISUAL_THEME, settings.visualTheme.name)
            .putString(KEY_ACCENT_ID, settings.accent.id)
            .putString(KEY_MOTION_LEVEL, settings.motionLevel.name)
            .putString(KEY_LAYOUT_DENSITY, settings.layoutDensity.name)
            .putFloat(KEY_GLASS_OPACITY, settings.glassOpacity)
            .putFloat(KEY_BORDER_INTENSITY, settings.borderIntensity)
            .putFloat(KEY_ATMOSPHERE_INTENSITY, settings.atmosphereIntensity)
            .putString(KEY_ACTIVE_CUSTOM_THEME_ID, settings.activeCustomThemeId)
            .putString(KEY_CUSTOM_THEME_JSON, settings.customThemeJson)
            .apply()
        _themeState.value = settings
    }

    fun resetToDefaults() {
        val defaults = ThemeSettings()
        updateAll(defaults)
    }

    companion object {
        const val PREFS_NAME = "void_theme_prefs"
        const val KEY_VISUAL_THEME = "visual_theme"
        const val KEY_ACCENT_ID = "accent_id"
        const val KEY_MOTION_LEVEL = "motion_level"
        const val KEY_LAYOUT_DENSITY = "layout_density"
        const val KEY_GLASS_OPACITY = "glass_opacity"
        const val KEY_BORDER_INTENSITY = "border_intensity"
        const val KEY_ATMOSPHERE_INTENSITY = "atmosphere_intensity"
        const val KEY_ACTIVE_CUSTOM_THEME_ID = "active_custom_theme_id"
        const val KEY_CUSTOM_THEME_JSON = "custom_theme_json"

        @Volatile
        private var instance: ThemePreferences? = null

        fun getInstance(context: Context): ThemePreferences {
            return instance ?: synchronized(this) {
                instance ?: ThemePreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
