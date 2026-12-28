package com.example.feature.customization

import androidx.compose.runtime.Immutable
import com.example.feature.customization.model.VoidCustomTheme

/**
 * UI State for the VOID Theme Creator.
 */
@Immutable
data class ThemeCreatorUiState(
    val draftTheme: VoidCustomTheme = VoidCustomTheme(),
    val initialSavedTheme: VoidCustomTheme = VoidCustomTheme(),
    val activeColorProperty: String = "ACCENT",
    val hasUnsavedChanges: Boolean = false,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
    val showResetDraftDialog: Boolean = false
)
