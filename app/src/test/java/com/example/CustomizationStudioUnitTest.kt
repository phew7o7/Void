package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent
import com.example.core.ui.theme.VoidSpacing
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.PrimaryEntryPoint
import com.example.data.settings.ThemePreferences
import com.example.feature.customization.CustomizationStudioViewModel
import com.example.feature.customization.model.CustomizationCategory
import com.example.feature.customization.model.VoidCustomTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.compose.ui.unit.dp

@RunWith(RobolectricTestRunner::class)
class CustomizationStudioUnitTest {

    private lateinit var context: Context
    private lateinit var themePreferences: ThemePreferences
    private lateinit var modulePreferences: ModulePreferences
    private lateinit var horrorPreferences: HorrorPreferences
    private lateinit var viewModel: CustomizationStudioViewModel

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        themePreferences = ThemePreferences.getInstance(context)
        themePreferences.resetToDefaults()

        modulePreferences = ModulePreferences(context)
        modulePreferences.primaryEntryPoint = PrimaryEntryPoint.WORLD

        horrorPreferences = HorrorPreferences.getInstance(context)
        horrorPreferences.setHorrorLevel(HorrorLevel.NORMAL)

        viewModel = CustomizationStudioViewModel(
            themePreferences = themePreferences,
            modulePreferences = modulePreferences,
            horrorPreferences = horrorPreferences
        )
    }

    @Test
    fun customizationStudio_initialStateMatchesPreferences() {
        val state = viewModel.uiState.value
        assertEquals(CustomizationCategory.APPEARANCE, state.selectedCategory)
        assertEquals(VisualTheme.NIGHT_FOREST, state.visualTheme)
        assertEquals(VoidAccent.Default, state.accent)
        assertEquals(MotionLevel.NORMAL, state.motionLevel)
        assertEquals(LayoutDensity.BALANCED, state.layoutDensity)
        assertEquals(1.0f, state.glassOpacity, 0.01f)
        assertEquals(1.0f, state.borderIntensity, 0.01f)
        assertEquals(1.0f, state.atmosphereIntensity, 0.01f)
        assertEquals(PrimaryEntryPoint.WORLD, state.primaryEntryPoint)
        assertEquals(HorrorLevel.NORMAL, state.horrorLevel)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun themeSwitching_updatesDraftAndAppliesCleanly() {
        // Switch to Sky
        viewModel.updateVisualTheme(VisualTheme.SKY)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(VisualTheme.SKY, viewModel.uiState.value.visualTheme)

        // Preferences shouldn't update until Apply is clicked
        assertEquals(VisualTheme.NIGHT_FOREST, themePreferences.visualTheme)

        // Apply changes
        viewModel.applyChanges()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(VisualTheme.SKY, themePreferences.visualTheme)
    }

    @Test
    fun accentChanges_persistsCorrectly() {
        viewModel.updateAccent(VoidAccent.Amethyst)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.applyChanges()
        assertEquals(VoidAccent.Amethyst.id, themePreferences.accent.id)
    }

    @Test
    fun glassAndAtmosphereControls_areSafelyBounded() {
        // Values exceeding safe bounds are clamped
        viewModel.updateGlassOpacity(2.5f)
        viewModel.updateBorderIntensity(0.1f)
        viewModel.updateAtmosphereIntensity(3.0f)

        val state = viewModel.uiState.value
        assertEquals(1.5f, state.glassOpacity, 0.01f)
        assertEquals(0.4f, state.borderIntensity, 0.01f)
        assertEquals(1.6f, state.atmosphereIntensity, 0.01f)

        viewModel.applyChanges()
        assertEquals(1.5f, themePreferences.glassOpacity, 0.01f)
        assertEquals(0.4f, themePreferences.borderIntensity, 0.01f)
        assertEquals(1.6f, themePreferences.atmosphereIntensity, 0.01f)
    }

    @Test
    fun densityPresets_respectAccessibilityTouchTargets() {
        // 1. Spacious
        val spaciousSpacing = VoidSpacing.create(LayoutDensity.SPACIOUS)
        assertEquals(20.dp, spaciousSpacing.cardContentPadding)
        assertEquals(48.dp, spaciousSpacing.minTouchTarget)

        // 2. Balanced
        val balancedSpacing = VoidSpacing.create(LayoutDensity.BALANCED)
        assertEquals(16.dp, balancedSpacing.cardContentPadding)
        assertEquals(48.dp, balancedSpacing.minTouchTarget)

        // 3. Compact
        val compactSpacing = VoidSpacing.create(LayoutDensity.COMPACT)
        assertEquals(12.dp, compactSpacing.cardContentPadding)
        // CRITICAL ACCESSIBILITY REQUIREMENT: Min touch target MUST remain 48dp
        assertEquals(48.dp, compactSpacing.minTouchTarget)
    }

    @Test
    fun navigationPreferences_persistsPrimaryEntryPoint() {
        viewModel.updatePrimaryEntryPoint(PrimaryEntryPoint.DASHBOARD)
        viewModel.applyChanges()

        assertEquals(PrimaryEntryPoint.DASHBOARD, modulePreferences.primaryEntryPoint)
    }

    @Test
    fun horrorIntegration_isCompletelyDecoupledFromTheme() {
        // Set Sky theme + Horror Level 4 (DEEP)
        viewModel.updateVisualTheme(VisualTheme.SKY)
        viewModel.updateHorrorLevel(HorrorLevel.DEEP)
        viewModel.applyChanges()

        assertEquals(VisualTheme.SKY, themePreferences.visualTheme)
        assertEquals(HorrorLevel.DEEP, horrorPreferences.horrorLevel.value)
    }

    @Test
    fun revertWorkflow_restoresOriginalConfiguration() {
        // Change multiple settings
        viewModel.updateVisualTheme(VisualTheme.SKY)
        viewModel.updateAccent(VoidAccent.Red)
        viewModel.updateLayoutDensity(LayoutDensity.COMPACT)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        // Revert
        viewModel.revertChanges()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(VisualTheme.NIGHT_FOREST, viewModel.uiState.value.visualTheme)
        assertEquals(VoidAccent.Default, viewModel.uiState.value.accent)
        assertEquals(LayoutDensity.BALANCED, viewModel.uiState.value.layoutDensity)
    }

    @Test
    fun resetCurrentCategory_onlyAffectsActiveCategory() {
        // Select Glass category and update glass opacity
        viewModel.selectCategory(CustomizationCategory.GLASS)
        viewModel.updateGlassOpacity(1.4f)

        // Also change theme (Appearance category)
        viewModel.updateVisualTheme(VisualTheme.SKY)

        // Reset category (which is GLASS)
        viewModel.resetCurrentCategory()

        // Glass opacity should be reset to default 1.0f
        assertEquals(1.0f, viewModel.uiState.value.glassOpacity, 0.01f)
        // Appearance (theme) should remain SKY!
        assertEquals(VisualTheme.SKY, viewModel.uiState.value.visualTheme)
    }

    @Test
    fun resetAll_resetsEverythingToDefaults() {
        viewModel.updateVisualTheme(VisualTheme.SKY)
        viewModel.updateAccent(VoidAccent.Amethyst)
        viewModel.updateLayoutDensity(LayoutDensity.SPACIOUS)
        viewModel.updateHorrorLevel(HorrorLevel.MAXIMUM)
        viewModel.updatePrimaryEntryPoint(PrimaryEntryPoint.FEED)

        viewModel.resetAll()

        val state = viewModel.uiState.value
        assertEquals(VisualTheme.NIGHT_FOREST, state.visualTheme)
        assertEquals(VoidAccent.Default, state.accent)
        assertEquals(LayoutDensity.BALANCED, state.layoutDensity)
        assertEquals(HorrorLevel.NORMAL, state.horrorLevel)
        assertEquals(PrimaryEntryPoint.WORLD, state.primaryEntryPoint)
        assertTrue(state.hasUnsavedChanges)

        viewModel.applyChanges()
        assertEquals(VisualTheme.NIGHT_FOREST, themePreferences.visualTheme)
        assertEquals(HorrorLevel.NORMAL, horrorPreferences.horrorLevel.value)
    }

    @Test
    fun voidCustomThemeModel_preservesExtensibilityAttributes() {
        val theme = VoidCustomTheme(
            id = "custom_twilight",
            name = "Twilight",
            description = "Ethereal twilight atmosphere",
            isCustom = true,
            environment = VisualTheme.NIGHT_FOREST,
            accentColorHex = "#9E74BF",
            layoutDensity = LayoutDensity.SPACIOUS,
            glassOpacity = 0.9f,
            borderIntensity = 1.2f,
            atmosphereIntensity = 1.1f
        )

        assertEquals("custom_twilight", theme.id)
        assertTrue(theme.isCustom)
        assertEquals(VisualTheme.NIGHT_FOREST, theme.environment)
        assertEquals("#9E74BF", theme.accentColorHex)
        assertEquals(LayoutDensity.SPACIOUS, theme.layoutDensity)
        assertEquals(0.9f, theme.glassOpacity, 0.01f)
    }
}
