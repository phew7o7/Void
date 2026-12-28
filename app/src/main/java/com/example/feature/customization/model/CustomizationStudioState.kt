package com.example.feature.customization.model

import androidx.compose.runtime.Immutable
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent
import com.example.data.settings.PrimaryEntryPoint

/**
 * Immutable State representing the active draft and persistent configuration in Customization Studio.
 */
@Immutable
data class CustomizationStudioState(
    // Active category in the studio
    val selectedCategory: CustomizationCategory = CustomizationCategory.APPEARANCE,

    // Draft Customization Values
    val visualTheme: VisualTheme = VisualTheme.NIGHT_FOREST,
    val accent: VoidAccent = VoidAccent.Default,
    val motionLevel: MotionLevel = MotionLevel.NORMAL,
    val layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    val glassOpacity: Float = 1.0f,
    val borderIntensity: Float = 1.0f,
    val atmosphereIntensity: Float = 1.0f,
    val primaryEntryPoint: PrimaryEntryPoint = PrimaryEntryPoint.WORLD,
    val horrorLevel: HorrorLevel = HorrorLevel.NORMAL,

    // High contrast border override for accessibility
    val highContrastBorders: Boolean = false,

    // Custom Theme Presets
    val savedThemes: List<VoidCustomTheme> = listOf(VoidCustomTheme.CANONICAL_NIGHT_FOREST, VoidCustomTheme.CANONICAL_SKY),
    val activeThemeId: String = VoidCustomTheme.CANONICAL_NIGHT_FOREST.id,
    val themeToDelete: VoidCustomTheme? = null,
    val showDeleteThemeDialog: Boolean = false,

    // Persona Presets & Snapshots
    val activePersonaPreset: PersonaPreset? = null,
    val snapshots: List<com.example.feature.customization.snapshot.CustomizationSnapshot> = emptyList(),
    val showSaveSnapshotDialog: Boolean = false,
    val snapshotToRestore: com.example.feature.customization.snapshot.CustomizationSnapshot? = null,
    val showRestoreSnapshotDialog: Boolean = false,

    // Apply / Revert tracking
    val hasUnsavedChanges: Boolean = false,
    val isSaving: Boolean = false,
    val showResetCategoryDialog: Boolean = false,
    val showResetAllDialog: Boolean = false
)
