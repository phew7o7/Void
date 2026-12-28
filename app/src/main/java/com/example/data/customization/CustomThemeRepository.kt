package com.example.data.customization

import com.example.feature.customization.model.VoidCustomTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for managing user-created VOID themes and presets.
 * Abstracted so cloud synchronization can be introduced in the future without altering UI code.
 */
interface CustomThemeRepository {
    /**
     * All available themes: Canonical presets followed by user-created themes.
     */
    val themes: StateFlow<List<VoidCustomTheme>>

    /**
     * Currently active theme ID.
     */
    val activeThemeId: StateFlow<String>

    /**
     * Retrieves a theme by its ID.
     */
    fun getThemeById(id: String): VoidCustomTheme?

    /**
     * Saves or updates a custom theme.
     * Canonical presets cannot be overwritten; attempting to do so returns failure.
     */
    suspend fun saveTheme(theme: VoidCustomTheme): Result<VoidCustomTheme>

    /**
     * Duplicates an existing theme with a new ID and distinct name.
     */
    suspend fun duplicateTheme(sourceId: String, newName: String? = null): Result<VoidCustomTheme>

    /**
     * Deletes a user-created theme.
     * If the deleted theme is currently active, safely falls back to Night Forest.
     * Canonical presets cannot be deleted.
     */
    suspend fun deleteTheme(id: String): Result<Unit>

    /**
     * Activates a theme by its ID.
     */
    suspend fun setActiveTheme(id: String): Result<Unit>

    /**
     * Resets active theme to VOID default (Night Forest).
     * Does NOT delete user's saved themes.
     */
    suspend fun resetToDefault(): Result<Unit>
}
