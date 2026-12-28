package com.example

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidAccent
import com.example.core.ui.theme.VoidSpacing
import com.example.data.customization.LocalCustomThemeRepository
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.PrimaryEntryPoint
import com.example.data.settings.ThemePreferences
import com.example.feature.customization.CustomizationStudioViewModel
import com.example.feature.customization.model.CustomizationCategory
import com.example.feature.customization.model.PersonaPreset
import com.example.feature.customization.snapshot.LocalCustomizationSnapshotRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrossSystemPersonalizationUnitTest {

    private lateinit var context: Context
    private lateinit var themePreferences: ThemePreferences
    private lateinit var modulePreferences: ModulePreferences
    private lateinit var horrorPreferences: HorrorPreferences
    private lateinit var customThemeRepository: LocalCustomThemeRepository
    private lateinit var snapshotRepository: LocalCustomizationSnapshotRepository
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

        // Clear test snapshots
        val snapshotPrefs = context.getSharedPreferences(LocalCustomizationSnapshotRepository.PREFS_NAME, Context.MODE_PRIVATE)
        snapshotPrefs.edit().clear().commit()

        customThemeRepository = LocalCustomThemeRepository(context, themePreferences)
        snapshotRepository = LocalCustomizationSnapshotRepository(context, themePreferences, modulePreferences, horrorPreferences)

        viewModel = CustomizationStudioViewModel(
            themePreferences = themePreferences,
            modulePreferences = modulePreferences,
            horrorPreferences = horrorPreferences,
            customThemeRepository = customThemeRepository,
            snapshotRepository = snapshotRepository
        )
    }

    @Test
    fun personaPresets_applySettingsConsistently() {
        // 1. Calm Preset
        viewModel.applyPersonaPreset(PersonaPreset.CALM)
        var state = viewModel.uiState.value
        assertEquals(VisualTheme.SKY, state.visualTheme)
        assertEquals(VoidAccent.Blue, state.accent)
        assertEquals(LayoutDensity.BALANCED, state.layoutDensity)
        assertEquals(0.75f, state.glassOpacity, 0.01f)
        assertTrue(state.hasUnsavedChanges)

        // 2. Void Preset
        viewModel.applyPersonaPreset(PersonaPreset.VOID)
        state = viewModel.uiState.value
        assertEquals(VisualTheme.NIGHT_FOREST, state.visualTheme)
        assertEquals(VoidAccent.Default, state.accent)
        assertEquals(LayoutDensity.SPACIOUS, state.layoutDensity)
        assertEquals(1.1f, state.glassOpacity, 0.01f)

        // 3. Minimal Preset
        viewModel.applyPersonaPreset(PersonaPreset.MINIMAL)
        state = viewModel.uiState.value
        assertEquals(MotionLevel.REDUCED, state.motionLevel)
        assertEquals(LayoutDensity.COMPACT, state.layoutDensity)
        assertEquals(0.55f, state.glassOpacity, 0.01f)

        // 4. Archive Preset
        viewModel.applyPersonaPreset(PersonaPreset.ARCHIVE)
        state = viewModel.uiState.value
        assertEquals(VoidAccent.Solar, state.accent)
        assertEquals(0.9f, state.glassOpacity, 0.01f)
    }

    @Test
    fun snapshotSaveAndRestore_restoresCompleteVisualConfiguration() = runBlocking {
        // Configure custom environment
        themePreferences.visualTheme = VisualTheme.SKY
        themePreferences.accent = VoidAccent.Solar
        themePreferences.glassOpacity = 0.65f
        themePreferences.borderIntensity = 1.3f
        themePreferences.layoutDensity = LayoutDensity.COMPACT
        modulePreferences.primaryEntryPoint = PrimaryEntryPoint.FEED
        horrorPreferences.setHorrorLevel(HorrorLevel.ANOMALOUS)

        // Save snapshot
        val saveResult = snapshotRepository.saveSnapshot("Daylight Solar", "Custom test configuration")
        assertTrue(saveResult.isSuccess)
        val snapshot = saveResult.getOrThrow()

        // Mutate preferences to something completely different
        themePreferences.visualTheme = VisualTheme.NIGHT_FOREST
        themePreferences.accent = VoidAccent.Red
        themePreferences.glassOpacity = 1.2f
        themePreferences.layoutDensity = LayoutDensity.SPACIOUS
        modulePreferences.primaryEntryPoint = PrimaryEntryPoint.DASHBOARD
        horrorPreferences.setHorrorLevel(HorrorLevel.NORMAL)

        // Restore snapshot
        val restoreResult = snapshotRepository.restoreSnapshot(snapshot.id)
        assertTrue(restoreResult.isSuccess)

        // Verify restoration
        val restoredTheme = themePreferences.themeState.value
        assertEquals(VisualTheme.SKY, restoredTheme.visualTheme)
        assertEquals(VoidAccent.Solar.id, restoredTheme.accent.id)
        assertEquals(0.65f, restoredTheme.glassOpacity, 0.01f)
        assertEquals(1.3f, restoredTheme.borderIntensity, 0.01f)
        assertEquals(LayoutDensity.COMPACT, restoredTheme.layoutDensity)
        assertEquals(PrimaryEntryPoint.FEED, modulePreferences.primaryEntryPoint)
        assertEquals(HorrorLevel.ANOMALOUS, horrorPreferences.horrorLevel.value)
    }

    @Test
    fun snapshotIsolation_onlyPersistsVisualAndPresentationState() {
        val snapshot = snapshotRepository.getSnapshotById("non_existent")
        // Verify JSON representation has no social, account, or secret keys
        val testSnapshot = com.example.feature.customization.snapshot.CustomizationSnapshot(
            name = "Isolation Check",
            visualTheme = VisualTheme.NIGHT_FOREST
        )
        val json = testSnapshot.toJson()
        assertFalse(json.contains("password"))
        assertFalse(json.contains("token"))
        assertFalse(json.contains("credential"))
        assertFalse(json.contains("message"))
        assertFalse(json.contains("email"))
    }

    @Test
    fun densityConsistency_guaranteesMinimumTouchTargets() {
        // Compact density reduces internal spacing but MUST keep minimum interactive touch target at 48.dp
        val compactSpacing = VoidSpacing.create(LayoutDensity.COMPACT)
        assertEquals(12.dp, compactSpacing.cardContentPadding)
        assertEquals(8.dp, compactSpacing.itemSpacing)
        assertEquals(48.dp, compactSpacing.minTouchTarget)

        // Spacious density
        val spaciousSpacing = VoidSpacing.create(LayoutDensity.SPACIOUS)
        assertEquals(20.dp, spaciousSpacing.cardContentPadding)
        assertEquals(16.dp, spaciousSpacing.itemSpacing)
        assertEquals(48.dp, spaciousSpacing.minTouchTarget)
    }

    @Test
    fun resetSafety_categoryResetDoesNotAffectOtherCategories() {
        // Set Appearance to Sky
        viewModel.updateVisualTheme(VisualTheme.SKY)
        // Set Glass to 1.4f
        viewModel.updateGlassOpacity(1.4f)
        // Set Density to Compact
        viewModel.updateLayoutDensity(LayoutDensity.COMPACT)

        // Select Glass category and reset it
        viewModel.selectCategory(CustomizationCategory.GLASS)
        viewModel.resetCurrentCategory()

        val state = viewModel.uiState.value
        // Glass opacity should be reset to default 1.0f
        assertEquals(1.0f, state.glassOpacity, 0.01f)
        // Appearance (Sky) and Layout (Compact) must remain preserved!
        assertEquals(VisualTheme.SKY, state.visualTheme)
        assertEquals(LayoutDensity.COMPACT, state.layoutDensity)
    }

    @Test
    fun horrorIndependence_coexistsWithoutResettingTheme() = runBlocking {
        // Custom theme + Level 0
        themePreferences.visualTheme = VisualTheme.SKY
        horrorPreferences.setHorrorLevel(HorrorLevel.NORMAL)
        assertEquals(VisualTheme.SKY, themePreferences.visualTheme)
        assertEquals(HorrorLevel.NORMAL, horrorPreferences.horrorLevel.value)

        // Custom theme + Level 4
        horrorPreferences.setHorrorLevel(HorrorLevel.DEEP)
        assertEquals(VisualTheme.SKY, themePreferences.visualTheme)
        assertEquals(HorrorLevel.DEEP, horrorPreferences.horrorLevel.value)

        // Reset theme settings does NOT touch horror level
        themePreferences.resetToDefaults()
        assertEquals(VisualTheme.NIGHT_FOREST, themePreferences.visualTheme)
        assertEquals(HorrorLevel.DEEP, horrorPreferences.horrorLevel.value)
    }
}
