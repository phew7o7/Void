package com.example.data.customization

import android.content.Context
import android.content.SharedPreferences
import com.example.core.ui.environment.VisualTheme
import com.example.data.settings.ThemePreferences
import com.example.feature.customization.model.VoidCustomTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.UUID

/**
 * Local implementation of CustomThemeRepository using SharedPreferences for persistence.
 *
 * Guarantees:
 * - Canonical VOID presets (Night Forest & Sky) are protected and never deleted or overwritten.
 * - Active theme deletion automatically falls back to canonical Night Forest safely.
 * - Theme, horror, character, and navigation settings remain strictly decoupled.
 */
class LocalCustomThemeRepository(
    context: Context,
    private val themePreferences: ThemePreferences = ThemePreferences.getInstance(context)
) : CustomThemeRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themes = MutableStateFlow<List<VoidCustomTheme>>(emptyList())
    override val themes: StateFlow<List<VoidCustomTheme>> = _themes.asStateFlow()

    private val _activeThemeId = MutableStateFlow(
        themePreferences.activeCustomThemeId ?: VoidCustomTheme.CANONICAL_NIGHT_FOREST.id
    )
    override val activeThemeId: StateFlow<String> = _activeThemeId.asStateFlow()

    init {
        loadThemesFromStorage()
    }

    private fun loadThemesFromStorage() {
        val userThemes = mutableListOf<VoidCustomTheme>()
        val savedJsonArrayStr = prefs.getString(KEY_SAVED_THEMES_ARRAY, null)
        if (!savedJsonArrayStr.isNullOrBlank()) {
            try {
                val jsonArray = JSONArray(savedJsonArrayStr)
                for (i in 0 until jsonArray.length()) {
                    val themeJsonStr = jsonArray.getString(i)
                    VoidCustomTheme.fromJson(themeJsonStr)?.let {
                        userThemes.add(it)
                    }
                }
            } catch (e: Exception) {
                // Graceful fallback to presets if corrupted
            }
        }

        // Always prepend canonical presets: Night Forest and Sky
        val allThemes = mutableListOf<VoidCustomTheme>()
        allThemes.add(VoidCustomTheme.CANONICAL_NIGHT_FOREST)
        allThemes.add(VoidCustomTheme.CANONICAL_SKY)
        allThemes.addAll(userThemes)

        _themes.value = allThemes

        // Ensure activeThemeId points to an existing theme, otherwise fallback to Night Forest
        val currentActiveId = themePreferences.activeCustomThemeId
        if (currentActiveId != null && allThemes.none { it.id == currentActiveId }) {
            _activeThemeId.value = VoidCustomTheme.CANONICAL_NIGHT_FOREST.id
            themePreferences.activeCustomThemeId = VoidCustomTheme.CANONICAL_NIGHT_FOREST.id
            themePreferences.customThemeJson = null
        }
    }

    private fun persistUserThemes() {
        val userThemes = _themes.value.filter { it.isCustom }
        val jsonArray = JSONArray()
        for (theme in userThemes) {
            jsonArray.put(theme.toJson())
        }
        prefs.edit().putString(KEY_SAVED_THEMES_ARRAY, jsonArray.toString()).apply()
    }

    override fun getThemeById(id: String): VoidCustomTheme? {
        return _themes.value.find { it.id == id }
    }

    override suspend fun saveTheme(theme: VoidCustomTheme): Result<VoidCustomTheme> {
        if (theme.id == VoidCustomTheme.CANONICAL_NIGHT_FOREST.id || theme.id == VoidCustomTheme.CANONICAL_SKY.id) {
            return Result.failure(IllegalArgumentException("Canonical VOID themes cannot be overwritten."))
        }

        val updatedTheme = theme.copy(
            isCustom = true,
            updatedAt = System.currentTimeMillis()
        )

        val currentList = _themes.value.toMutableList()
        val existingIndex = currentList.indexOfFirst { it.id == updatedTheme.id }
        if (existingIndex != -1) {
            currentList[existingIndex] = updatedTheme
        } else {
            currentList.add(updatedTheme)
        }

        _themes.value = currentList
        persistUserThemes()

        // If currently active, refresh preferences state
        if (_activeThemeId.value == updatedTheme.id) {
            syncThemeToPreferences(updatedTheme)
        }

        return Result.success(updatedTheme)
    }

    override suspend fun duplicateTheme(sourceId: String, newName: String?): Result<VoidCustomTheme> {
        val sourceTheme = getThemeById(sourceId)
            ?: return Result.failure(NoSuchElementException("Source theme not found."))

        val targetName = if (!newName.isNullOrBlank()) {
            newName
        } else {
            "${sourceTheme.name} (Copy)"
        }

        val duplicate = sourceTheme.copy(
            id = UUID.randomUUID().toString(),
            name = targetName,
            isCustom = true,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        val currentList = _themes.value.toMutableList()
        currentList.add(duplicate)
        _themes.value = currentList
        persistUserThemes()

        return Result.success(duplicate)
    }

    override suspend fun deleteTheme(id: String): Result<Unit> {
        if (id == VoidCustomTheme.CANONICAL_NIGHT_FOREST.id || id == VoidCustomTheme.CANONICAL_SKY.id) {
            return Result.failure(IllegalArgumentException("Canonical VOID themes cannot be deleted."))
        }

        val currentList = _themes.value.toMutableList()
        val removed = currentList.removeAll { it.id == id }
        if (!removed) {
            return Result.failure(NoSuchElementException("Theme not found."))
        }

        _themes.value = currentList
        persistUserThemes()

        // Active-theme delete safety fallback
        if (_activeThemeId.value == id) {
            setActiveTheme(VoidCustomTheme.CANONICAL_NIGHT_FOREST.id)
        }

        return Result.success(Unit)
    }

    override suspend fun setActiveTheme(id: String): Result<Unit> {
        val theme = getThemeById(id)
            ?: return Result.failure(NoSuchElementException("Theme $id not found."))

        _activeThemeId.value = id
        syncThemeToPreferences(theme)
        return Result.success(Unit)
    }

    override suspend fun resetToDefault(): Result<Unit> {
        return setActiveTheme(VoidCustomTheme.CANONICAL_NIGHT_FOREST.id)
    }

    private fun syncThemeToPreferences(theme: VoidCustomTheme) {
        if (!theme.isCustom) {
            themePreferences.activeCustomThemeId = theme.id
            themePreferences.customThemeJson = null
            themePreferences.visualTheme = theme.environment
            themePreferences.layoutDensity = theme.layoutDensity
            themePreferences.glassOpacity = theme.glassOpacity
            themePreferences.borderIntensity = theme.borderIntensity
            themePreferences.atmosphereIntensity = theme.atmosphereIntensity
            themePreferences.motionLevel = theme.motionLevel
        } else {
            themePreferences.activeCustomThemeId = theme.id
            themePreferences.customThemeJson = theme.toJson()
            themePreferences.visualTheme = theme.environment
            themePreferences.layoutDensity = theme.layoutDensity
            themePreferences.glassOpacity = theme.glassOpacity
            themePreferences.borderIntensity = theme.borderIntensity
            themePreferences.atmosphereIntensity = theme.atmosphereIntensity
            themePreferences.motionLevel = theme.motionLevel
        }
    }

    companion object {
        const val PREFS_NAME = "void_custom_themes_prefs"
        const val KEY_SAVED_THEMES_ARRAY = "saved_themes_json_array"

        @Volatile
        private var instance: LocalCustomThemeRepository? = null

        fun getInstance(context: Context): LocalCustomThemeRepository {
            return instance ?: synchronized(this) {
                instance ?: LocalCustomThemeRepository(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
