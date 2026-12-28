package com.example.feature.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent
import com.example.data.customization.CustomThemeRepository
import com.example.feature.customization.model.PersonaPreset
import com.example.feature.customization.snapshot.CustomizationSnapshot
import com.example.feature.customization.snapshot.CustomizationSnapshotRepository
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.PrimaryEntryPoint
import com.example.data.settings.ThemePreferences
import com.example.data.settings.ThemeSettings
import com.example.feature.customization.model.CustomizationCategory
import com.example.feature.customization.model.CustomizationStudioState
import com.example.feature.customization.model.VoidCustomTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the VOID Customization Studio.
 *
 * Implements an Apply/Revert editing workflow, Custom Presets, Persona Presets, and Local Snapshots.
 */
class CustomizationStudioViewModel(
    private val themePreferences: ThemePreferences,
    private val modulePreferences: ModulePreferences,
    private val horrorPreferences: HorrorPreferences,
    private val customThemeRepository: CustomThemeRepository? = null,
    private val snapshotRepository: CustomizationSnapshotRepository? = null
) : ViewModel() {

    private var initialSavedThemeSettings = themePreferences.themeState.value
    private var initialSavedEntryPoint = modulePreferences.state.value.primaryEntryPoint
    private var initialSavedHorrorLevel = horrorPreferences.horrorLevel.value

    private val _uiState = MutableStateFlow(
        CustomizationStudioState(
            visualTheme = initialSavedThemeSettings.visualTheme,
            accent = initialSavedThemeSettings.accent,
            motionLevel = initialSavedThemeSettings.motionLevel,
            layoutDensity = initialSavedThemeSettings.layoutDensity,
            glassOpacity = initialSavedThemeSettings.glassOpacity,
            borderIntensity = initialSavedThemeSettings.borderIntensity,
            atmosphereIntensity = initialSavedThemeSettings.atmosphereIntensity,
            primaryEntryPoint = initialSavedEntryPoint,
            horrorLevel = initialSavedHorrorLevel,
            savedThemes = customThemeRepository?.themes?.value ?: listOf(VoidCustomTheme.CANONICAL_NIGHT_FOREST, VoidCustomTheme.CANONICAL_SKY),
            activeThemeId = customThemeRepository?.activeThemeId?.value ?: themePreferences.activeCustomThemeId ?: VoidCustomTheme.CANONICAL_NIGHT_FOREST.id,
            snapshots = snapshotRepository?.snapshots?.value ?: emptyList(),
            hasUnsavedChanges = false
        )
    )
    val uiState: StateFlow<CustomizationStudioState> = _uiState.asStateFlow()

    init {
        customThemeRepository?.let { repo ->
            viewModelScope.launch {
                repo.themes.collect { themesList ->
                    _uiState.value = _uiState.value.copy(savedThemes = themesList)
                }
            }
            viewModelScope.launch {
                repo.activeThemeId.collect { activeId ->
                    _uiState.value = _uiState.value.copy(activeThemeId = activeId)
                }
            }
        }

        snapshotRepository?.let { repo ->
            viewModelScope.launch {
                repo.snapshots.collect { snapshotList ->
                    _uiState.value = _uiState.value.copy(snapshots = snapshotList)
                }
            }
        }
    }

    fun selectCategory(category: CustomizationCategory) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun updateVisualTheme(theme: VisualTheme) {
        _uiState.value = _uiState.value.copy(
            visualTheme = theme,
            hasUnsavedChanges = true
        )
    }

    fun updateAccent(accent: VoidAccent) {
        _uiState.value = _uiState.value.copy(
            accent = accent,
            hasUnsavedChanges = true
        )
    }

    fun updateMotionLevel(motionLevel: MotionLevel) {
        _uiState.value = _uiState.value.copy(
            motionLevel = motionLevel,
            hasUnsavedChanges = true
        )
    }

    fun updateLayoutDensity(density: LayoutDensity) {
        _uiState.value = _uiState.value.copy(
            layoutDensity = density,
            hasUnsavedChanges = true
        )
    }

    fun updateGlassOpacity(opacity: Float) {
        _uiState.value = _uiState.value.copy(
            glassOpacity = opacity.coerceIn(0.5f, 1.5f),
            hasUnsavedChanges = true
        )
    }

    fun updateBorderIntensity(intensity: Float) {
        _uiState.value = _uiState.value.copy(
            borderIntensity = intensity.coerceIn(0.4f, 1.6f),
            hasUnsavedChanges = true
        )
    }

    fun updateAtmosphereIntensity(intensity: Float) {
        _uiState.value = _uiState.value.copy(
            atmosphereIntensity = intensity.coerceIn(0.4f, 1.6f),
            hasUnsavedChanges = true
        )
    }

    fun updatePrimaryEntryPoint(entryPoint: PrimaryEntryPoint) {
        _uiState.value = _uiState.value.copy(
            primaryEntryPoint = entryPoint,
            hasUnsavedChanges = true
        )
    }

    fun updateHorrorLevel(level: HorrorLevel) {
        _uiState.value = _uiState.value.copy(
            horrorLevel = level,
            hasUnsavedChanges = true
        )
    }

    fun toggleHighContrastBorders(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(
            highContrastBorders = enabled,
            borderIntensity = if (enabled) 1.5f else 1.0f,
            hasUnsavedChanges = true
        )
    }

    fun showResetCategoryConfirmation(show: Boolean) {
        _uiState.value = _uiState.value.copy(showResetCategoryDialog = show)
    }

    fun showResetAllConfirmation(show: Boolean) {
        _uiState.value = _uiState.value.copy(showResetAllDialog = show)
    }

    /**
     * Resets only parameters within the active category to factory defaults.
     */
    fun resetCurrentCategory() {
        val current = _uiState.value
        val updated = when (current.selectedCategory) {
            CustomizationCategory.APPEARANCE -> current.copy(visualTheme = VisualTheme.NIGHT_FOREST)
            CustomizationCategory.ENVIRONMENT -> current.copy(atmosphereIntensity = 1.0f)
            CustomizationCategory.GLASS -> current.copy(glassOpacity = 1.0f, borderIntensity = 1.0f)
            CustomizationCategory.COLOR -> current.copy(accent = VoidAccent.Default)
            CustomizationCategory.TYPOGRAPHY -> current
            CustomizationCategory.LAYOUT -> current.copy(layoutDensity = LayoutDensity.BALANCED)
            CustomizationCategory.NAVIGATION -> current.copy(primaryEntryPoint = PrimaryEntryPoint.WORLD)
            CustomizationCategory.MOTION -> current.copy(motionLevel = MotionLevel.NORMAL)
            CustomizationCategory.ACCESSIBILITY -> current.copy(highContrastBorders = false, borderIntensity = 1.0f)
            CustomizationCategory.HORROR -> current.copy(horrorLevel = HorrorLevel.NORMAL)
        }
        _uiState.value = updated.copy(
            hasUnsavedChanges = true,
            showResetCategoryDialog = false
        )
    }

    /**
     * Resets all customization options across all categories to canonical defaults.
     */
    fun resetAll() {
        _uiState.value = _uiState.value.copy(
            visualTheme = VisualTheme.NIGHT_FOREST,
            accent = VoidAccent.Default,
            motionLevel = MotionLevel.NORMAL,
            layoutDensity = LayoutDensity.BALANCED,
            glassOpacity = 1.0f,
            borderIntensity = 1.0f,
            atmosphereIntensity = 1.0f,
            primaryEntryPoint = PrimaryEntryPoint.WORLD,
            horrorLevel = HorrorLevel.NORMAL,
            highContrastBorders = false,
            hasUnsavedChanges = true,
            showResetAllDialog = false
        )
    }

    /**
     * Commits all draft edits to preferences.
     */
    fun applyChanges() {
        val current = _uiState.value

        // 1. Commit Theme Settings
        val newThemeSettings = ThemeSettings(
            visualTheme = current.visualTheme,
            accent = current.accent,
            motionLevel = current.motionLevel,
            layoutDensity = current.layoutDensity,
            glassOpacity = current.glassOpacity,
            borderIntensity = current.borderIntensity,
            atmosphereIntensity = current.atmosphereIntensity
        )
        themePreferences.updateAll(newThemeSettings)
        initialSavedThemeSettings = newThemeSettings

        // 2. Commit Primary Entry Point
        modulePreferences.primaryEntryPoint = current.primaryEntryPoint
        initialSavedEntryPoint = current.primaryEntryPoint

        // 3. Commit Horror Level
        horrorPreferences.setHorrorLevel(current.horrorLevel)
        initialSavedHorrorLevel = current.horrorLevel

        _uiState.value = _uiState.value.copy(hasUnsavedChanges = false)
    }

    /**
     * Discards all draft edits and reverts to the originally loaded state.
     */
    fun revertChanges() {
        _uiState.value = _uiState.value.copy(
            visualTheme = initialSavedThemeSettings.visualTheme,
            accent = initialSavedThemeSettings.accent,
            motionLevel = initialSavedThemeSettings.motionLevel,
            layoutDensity = initialSavedThemeSettings.layoutDensity,
            glassOpacity = initialSavedThemeSettings.glassOpacity,
            borderIntensity = initialSavedThemeSettings.borderIntensity,
            atmosphereIntensity = initialSavedThemeSettings.atmosphereIntensity,
            primaryEntryPoint = initialSavedEntryPoint,
            horrorLevel = initialSavedHorrorLevel,
            hasUnsavedChanges = false
        )
    }

    // -------------------------------------------------------------
    // Custom Preset & Theme Management
    // -------------------------------------------------------------

    fun activateTheme(id: String) {
        customThemeRepository?.let { repo ->
            viewModelScope.launch {
                repo.setActiveTheme(id)
                val theme = repo.getThemeById(id)
                if (theme != null) {
                    _uiState.value = _uiState.value.copy(
                        visualTheme = theme.environment,
                        layoutDensity = theme.layoutDensity,
                        glassOpacity = theme.glassOpacity,
                        borderIntensity = theme.borderIntensity,
                        atmosphereIntensity = theme.atmosphereIntensity,
                        motionLevel = theme.motionLevel,
                        activeThemeId = id
                    )
                }
            }
        }
    }

    fun duplicateTheme(sourceId: String, onSuccess: ((VoidCustomTheme) -> Unit)? = null) {
        customThemeRepository?.let { repo ->
            viewModelScope.launch {
                val result = repo.duplicateTheme(sourceId)
                result.onSuccess { dup ->
                    onSuccess?.invoke(dup)
                }
            }
        }
    }

    fun promptDeleteTheme(theme: VoidCustomTheme) {
        if (!theme.isCustom) return // Canonical themes protected
        _uiState.value = _uiState.value.copy(
            themeToDelete = theme,
            showDeleteThemeDialog = true
        )
    }

    fun dismissDeleteTheme() {
        _uiState.value = _uiState.value.copy(
            themeToDelete = null,
            showDeleteThemeDialog = false
        )
    }

    fun confirmDeleteTheme() {
        val theme = _uiState.value.themeToDelete ?: return
        customThemeRepository?.let { repo ->
            viewModelScope.launch {
                repo.deleteTheme(theme.id)
                dismissDeleteTheme()
            }
        }
    }

    fun resetToDefaultTheme() {
        customThemeRepository?.let { repo ->
            viewModelScope.launch {
                repo.resetToDefault()
                _uiState.value = _uiState.value.copy(
                    visualTheme = VisualTheme.NIGHT_FOREST,
                    accent = VoidAccent.Default,
                    motionLevel = MotionLevel.NORMAL,
                    layoutDensity = LayoutDensity.BALANCED,
                    glassOpacity = 1.0f,
                    borderIntensity = 1.0f,
                    atmosphereIntensity = 1.0f,
                    activeThemeId = VoidCustomTheme.CANONICAL_NIGHT_FOREST.id
                )
            }
        }
    }

    // -------------------------------------------------------------
    // Persona Presets (Calm, Void, Minimal, Archive)
    // -------------------------------------------------------------

    fun applyPersonaPreset(preset: PersonaPreset) {
        _uiState.value = _uiState.value.copy(
            visualTheme = preset.visualTheme,
            accent = preset.accent,
            motionLevel = preset.motionLevel,
            layoutDensity = preset.layoutDensity,
            glassOpacity = preset.glassOpacity,
            borderIntensity = preset.borderIntensity,
            atmosphereIntensity = preset.atmosphereIntensity,
            activePersonaPreset = preset,
            hasUnsavedChanges = true
        )
    }

    // -------------------------------------------------------------
    // Local Customization Snapshots
    // -------------------------------------------------------------

    fun promptSaveSnapshot(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSaveSnapshotDialog = show)
    }

    fun saveSnapshot(name: String, description: String = "") {
        snapshotRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveSnapshot(name, description)
                _uiState.value = _uiState.value.copy(showSaveSnapshotDialog = false)
            }
        }
    }

    fun promptRestoreSnapshot(snapshot: CustomizationSnapshot) {
        _uiState.value = _uiState.value.copy(
            snapshotToRestore = snapshot,
            showRestoreSnapshotDialog = true
        )
    }

    fun dismissRestoreSnapshot() {
        _uiState.value = _uiState.value.copy(
            snapshotToRestore = null,
            showRestoreSnapshotDialog = false
        )
    }

    fun confirmRestoreSnapshot() {
        val snapshot = _uiState.value.snapshotToRestore ?: return
        snapshotRepository?.let { repo ->
            viewModelScope.launch {
                val result = repo.restoreSnapshot(snapshot.id)
                result.onSuccess { restored ->
                    _uiState.value = _uiState.value.copy(
                        visualTheme = restored.visualTheme,
                        accent = VoidAccent.fromId(restored.accentId),
                        motionLevel = restored.motionLevel,
                        layoutDensity = restored.layoutDensity,
                        glassOpacity = restored.glassOpacity,
                        borderIntensity = restored.borderIntensity,
                        atmosphereIntensity = restored.atmosphereIntensity,
                        primaryEntryPoint = restored.primaryEntryPoint,
                        horrorLevel = restored.horrorLevel,
                        activeThemeId = restored.activeCustomThemeId ?: VoidCustomTheme.CANONICAL_NIGHT_FOREST.id,
                        snapshotToRestore = null,
                        showRestoreSnapshotDialog = false,
                        hasUnsavedChanges = false
                    )
                    initialSavedThemeSettings = restored.toThemeSettings()
                    initialSavedEntryPoint = restored.primaryEntryPoint
                    initialSavedHorrorLevel = restored.horrorLevel
                }
            }
        }
    }

    fun deleteSnapshot(id: String) {
        snapshotRepository?.let { repo ->
            viewModelScope.launch {
                repo.deleteSnapshot(id)
            }
        }
    }
}
