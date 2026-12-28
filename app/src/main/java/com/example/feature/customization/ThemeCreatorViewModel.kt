package com.example.feature.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.data.customization.CustomThemeRepository
import com.example.feature.customization.model.VoidCustomTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * ViewModel for the VOID Theme Creator.
 *
 * Implements draft-based editing so live preview changes are isolated until saved or applied.
 */
class ThemeCreatorViewModel(
    private val themeRepository: CustomThemeRepository,
    initialThemeId: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(ThemeCreatorUiState())
    val uiState: StateFlow<ThemeCreatorUiState> = _uiState.asStateFlow()

    init {
        val existingTheme = if (!initialThemeId.isNullOrBlank()) {
            themeRepository.getThemeById(initialThemeId)
        } else {
            null
        }

        val baseTheme = if (existingTheme != null) {
            if (!existingTheme.isCustom) {
                // When editing a canonical theme, fork into a new editable custom theme
                existingTheme.copy(
                    id = UUID.randomUUID().toString(),
                    name = "${existingTheme.name} Custom",
                    isCustom = true
                )
            } else {
                existingTheme
            }
        } else {
            VoidCustomTheme(
                id = UUID.randomUUID().toString(),
                name = "Personal Void",
                isCustom = true
            )
        }

        _uiState.value = ThemeCreatorUiState(
            draftTheme = baseTheme,
            initialSavedTheme = baseTheme,
            hasUnsavedChanges = false
        )
    }

    fun updateName(name: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(name = name),
            hasUnsavedChanges = true
        )
    }

    fun updateEnvironment(environment: VisualTheme) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(environment = environment),
            hasUnsavedChanges = true
        )
    }

    fun setActiveColorProperty(property: String) {
        _uiState.value = _uiState.value.copy(activeColorProperty = property)
    }

    fun updateBackgroundColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(backgroundColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updateSurfaceColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(surfaceColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updateElevatedSurfaceColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(elevatedSurfaceColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updatePrimaryTextColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(primaryTextColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updateSecondaryTextColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(secondaryTextColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updateAccentColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(accentColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updateBorderColor(hex: String) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(borderColorHex = hex),
            hasUnsavedChanges = true
        )
    }

    fun updateGlassOpacity(opacity: Float) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(glassOpacity = opacity.coerceIn(0.2f, 1.2f)),
            hasUnsavedChanges = true
        )
    }

    fun updateGlassBlur(blur: Float) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(glassBlur = blur.coerceIn(0.2f, 2.0f)),
            hasUnsavedChanges = true
        )
    }

    fun updateBorderIntensity(intensity: Float) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(borderIntensity = intensity.coerceIn(0.4f, 1.8f)),
            hasUnsavedChanges = true
        )
    }

    fun updateAtmosphereIntensity(intensity: Float) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(atmosphereIntensity = intensity.coerceIn(0.4f, 1.8f)),
            hasUnsavedChanges = true
        )
    }

    fun updateLayoutDensity(density: LayoutDensity) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(layoutDensity = density),
            hasUnsavedChanges = true
        )
    }

    fun updateMotionLevel(motionLevel: MotionLevel) {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.draftTheme.copy(motionLevel = motionLevel),
            hasUnsavedChanges = true
        )
    }

    fun showResetDraftConfirmation(show: Boolean) {
        _uiState.value = _uiState.value.copy(showResetDraftDialog = show)
    }

    fun resetDraft() {
        _uiState.value = _uiState.value.copy(
            draftTheme = _uiState.value.initialSavedTheme,
            hasUnsavedChanges = false,
            showResetDraftDialog = false
        )
    }

    fun saveTheme(onSuccess: (VoidCustomTheme) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            val result = themeRepository.saveTheme(_uiState.value.draftTheme)
            result.onSuccess { savedTheme ->
                _uiState.value = _uiState.value.copy(
                    draftTheme = savedTheme,
                    initialSavedTheme = savedTheme,
                    hasUnsavedChanges = false,
                    isSaving = false,
                    savedSuccessfully = true
                )
                onSuccess(savedTheme)
            }.onFailure {
                _uiState.value = _uiState.value.copy(isSaving = false)
            }
        }
    }

    fun saveAsNew(onSuccess: (VoidCustomTheme) -> Unit) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true)
            val newTheme = _uiState.value.draftTheme.copy(
                id = UUID.randomUUID().toString(),
                name = "${_uiState.value.draftTheme.name} (Copy)",
                isCustom = true
            )
            val result = themeRepository.saveTheme(newTheme)
            result.onSuccess { savedTheme ->
                _uiState.value = _uiState.value.copy(
                    draftTheme = savedTheme,
                    initialSavedTheme = savedTheme,
                    hasUnsavedChanges = false,
                    isSaving = false,
                    savedSuccessfully = true
                )
                onSuccess(savedTheme)
            }.onFailure {
                _uiState.value = _uiState.value.copy(isSaving = false)
            }
        }
    }

    fun applyTheme(onSuccess: () -> Unit) {
        viewModelScope.launch {
            saveTheme { savedTheme ->
                viewModelScope.launch {
                    themeRepository.setActiveTheme(savedTheme.id)
                    onSuccess()
                }
            }
        }
    }
}
