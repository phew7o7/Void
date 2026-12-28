package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.data.customization.LocalCustomThemeRepository
import com.example.data.settings.HorrorPreferences
import com.example.data.settings.ModulePreferences
import com.example.data.settings.PrimaryEntryPoint
import com.example.data.settings.ThemePreferences
import com.example.feature.customization.ThemeCreatorViewModel
import com.example.feature.customization.model.VoidCustomTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class ThemeCreatorAndPresetUnitTest {

    private lateinit var context: Context
    private lateinit var themePreferences: ThemePreferences
    private lateinit var modulePreferences: ModulePreferences
    private lateinit var horrorPreferences: HorrorPreferences
    private lateinit var customThemeRepository: LocalCustomThemeRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        themePreferences = ThemePreferences.getInstance(context)
        themePreferences.resetToDefaults()

        modulePreferences = ModulePreferences(context)
        modulePreferences.primaryEntryPoint = PrimaryEntryPoint.WORLD

        horrorPreferences = HorrorPreferences.getInstance(context)
        horrorPreferences.setHorrorLevel(HorrorLevel.NORMAL)

        // Clear any saved custom themes in test preferences
        val prefs = context.getSharedPreferences(LocalCustomThemeRepository.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        customThemeRepository = LocalCustomThemeRepository(context, themePreferences)
    }

    @Test
    fun themeCreation_savesNewThemeToRepository() = runBlocking {
        val newTheme = VoidCustomTheme(
            id = UUID.randomUUID().toString(),
            name = "Midnight Violet",
            environment = VisualTheme.NIGHT_FOREST,
            backgroundColorHex = "#0B0C10",
            surfaceColorHex = "#1F2833",
            accentColorHex = "#9B51E0",
            primaryTextColorHex = "#FFFFFF",
            glassOpacity = 0.75f,
            layoutDensity = LayoutDensity.SPACIOUS
        )

        val saveResult = customThemeRepository.saveTheme(newTheme)
        assertTrue(saveResult.isSuccess)

        val retrieved = customThemeRepository.getThemeById(newTheme.id)
        assertNotNull(retrieved)
        assertEquals("Midnight Violet", retrieved?.name)
        assertEquals("#9B51E0", retrieved?.accentColorHex)
        assertTrue(retrieved?.isCustom == true)
    }

    @Test
    fun themeEditing_updatesExistingTheme() = runBlocking {
        val originalTheme = VoidCustomTheme(
            id = "theme_editable_1",
            name = "Ash Gray",
            accentColorHex = "#8094A8"
        )
        customThemeRepository.saveTheme(originalTheme)

        val updated = originalTheme.copy(
            name = "Charcoal Ash",
            accentColorHex = "#E056FD",
            glassOpacity = 0.9f
        )
        val editResult = customThemeRepository.saveTheme(updated)
        assertTrue(editResult.isSuccess)

        val retrieved = customThemeRepository.getThemeById("theme_editable_1")
        assertEquals("Charcoal Ash", retrieved?.name)
        assertEquals("#E056FD", retrieved?.accentColorHex)
        assertEquals(0.9f, retrieved?.glassOpacity ?: 0f, 0.01f)
    }

    @Test
    fun themeDuplication_createsDistinctCopy() = runBlocking {
        val sourceTheme = VoidCustomTheme(
            id = "source_theme",
            name = "Static Pulse",
            accentColorHex = "#00E676"
        )
        customThemeRepository.saveTheme(sourceTheme)

        val duplicateResult = customThemeRepository.duplicateTheme("source_theme")
        assertTrue(duplicateResult.isSuccess)

        val duplicate = duplicateResult.getOrThrow()
        assertTrue(duplicate.id != sourceTheme.id)
        assertEquals("Static Pulse (Copy)", duplicate.name)
        assertEquals("#00E676", duplicate.accentColorHex)
        assertTrue(duplicate.isCustom)
    }

    @Test
    fun canonicalThemeProtection_preventsDeleteAndOverwrite() = runBlocking {
        // Attempt to delete Night Forest
        val deleteResult = customThemeRepository.deleteTheme(VoidCustomTheme.CANONICAL_NIGHT_FOREST.id)
        assertFalse(deleteResult.isSuccess)

        // Attempt to delete Sky
        val deleteSkyResult = customThemeRepository.deleteTheme(VoidCustomTheme.CANONICAL_SKY.id)
        assertFalse(deleteSkyResult.isSuccess)

        // Attempt to overwrite canonical theme
        val overwriteResult = customThemeRepository.saveTheme(
            VoidCustomTheme.CANONICAL_NIGHT_FOREST.copy(name = "Hijacked")
        )
        assertFalse(overwriteResult.isSuccess)
    }

    @Test
    fun activeThemeFallback_fallsBackToNightForestOnDelete() = runBlocking {
        val customTheme = VoidCustomTheme(
            id = "theme_to_delete",
            name = "Ephemeral",
            isCustom = true
        )
        customThemeRepository.saveTheme(customTheme)

        // Activate it
        customThemeRepository.setActiveTheme("theme_to_delete")
        assertEquals("theme_to_delete", customThemeRepository.activeThemeId.value)

        // Delete active theme
        val deleteResult = customThemeRepository.deleteTheme("theme_to_delete")
        assertTrue(deleteResult.isSuccess)

        // Verify safe fallback to Night Forest
        assertEquals(VoidCustomTheme.CANONICAL_NIGHT_FOREST.id, customThemeRepository.activeThemeId.value)
        assertEquals(VisualTheme.NIGHT_FOREST, themePreferences.visualTheme)
    }

    @Test
    fun themePersistence_survivesReload() = runBlocking {
        val theme = VoidCustomTheme(
            id = "persisted_theme_id",
            name = "Deep Abyss",
            backgroundColorHex = "#050505",
            accentColorHex = "#F2994A",
            borderIntensity = 1.4f,
            atmosphereIntensity = 1.3f
        )
        customThemeRepository.saveTheme(theme)

        // Simulate application restart by instantiating new repository
        val reloadedRepository = LocalCustomThemeRepository(context, themePreferences)
        val loadedTheme = reloadedRepository.getThemeById("persisted_theme_id")

        assertNotNull(loadedTheme)
        assertEquals("Deep Abyss", loadedTheme?.name)
        assertEquals("#050505", loadedTheme?.backgroundColorHex)
        assertEquals("#F2994A", loadedTheme?.accentColorHex)
        assertEquals(1.4f, loadedTheme?.borderIntensity ?: 0f, 0.01f)
        assertEquals(1.3f, loadedTheme?.atmosphereIntensity ?: 0f, 0.01f)
    }

    @Test
    fun draftCancellationAndReset_restoresInitialState() {
        val baseTheme = VoidCustomTheme(
            id = "theme_draft_test",
            name = "Initial Name",
            accentColorHex = "#123456"
        )
        runBlocking {
            customThemeRepository.saveTheme(baseTheme)
        }

        val viewModel = ThemeCreatorViewModel(customThemeRepository, "theme_draft_test")
        assertEquals("Initial Name", viewModel.uiState.value.draftTheme.name)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        // Make draft changes
        viewModel.updateName("Unsaved Modified Name")
        viewModel.updateAccentColor("#ABCDEF")
        viewModel.updateGlassOpacity(0.3f)
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("Unsaved Modified Name", viewModel.uiState.value.draftTheme.name)

        // Reset draft
        viewModel.resetDraft()
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("Initial Name", viewModel.uiState.value.draftTheme.name)
        assertEquals("#123456", viewModel.uiState.value.draftTheme.accentColorHex)
    }

    @Test
    fun serializationDeserialization_handlesAllFieldsAccurately() {
        val original = VoidCustomTheme(
            id = "ser_test_id",
            name = "Quantum Dawn",
            description = "Ethereal sunrise over quantum landscape",
            isCustom = true,
            environment = VisualTheme.SKY,
            backgroundColorHex = "#FFFFFF",
            surfaceColorHex = "#F0F0F0",
            elevatedSurfaceColorHex = "#E0E0E0",
            primaryTextColorHex = "#111111",
            secondaryTextColorHex = "#555555",
            accentColorHex = "#336699",
            borderColorHex = "#CCCCCC",
            glassOpacity = 0.88f,
            glassBlur = 1.2f,
            borderIntensity = 1.1f,
            atmosphereIntensity = 0.9f,
            layoutDensity = LayoutDensity.COMPACT,
            motionLevel = MotionLevel.ENHANCED,
            typographyPreset = "MODERN",
            createdAt = 123456789L,
            updatedAt = 987654321L
        )

        val jsonString = original.toJson()
        val deserialized = VoidCustomTheme.fromJson(jsonString)

        assertNotNull(deserialized)
        assertEquals(original.id, deserialized?.id)
        assertEquals(original.name, deserialized?.name)
        assertEquals(original.description, deserialized?.description)
        assertEquals(original.environment, deserialized?.environment)
        assertEquals(original.accentColorHex, deserialized?.accentColorHex)
        assertEquals(original.glassOpacity, deserialized?.glassOpacity ?: 0f, 0.01f)
        assertEquals(original.layoutDensity, deserialized?.layoutDensity)
        assertEquals(original.motionLevel, deserialized?.motionLevel)
        assertEquals(original.createdAt, deserialized?.createdAt)
    }

    @Test
    fun contrastCalculation_warnsOnLowContrast() {
        // Poor contrast: white text on white surface
        val badContrastTheme = VoidCustomTheme(
            primaryTextColorHex = "#FFFFFF",
            surfaceColorHex = "#FFFFFF"
        )
        val badResult = badContrastTheme.checkContrast()
        assertTrue(badResult.isWarning)
        assertTrue(badResult.ratio < 3.0f)

        // Good contrast: white text on obsidian surface
        val goodContrastTheme = VoidCustomTheme(
            primaryTextColorHex = "#FFFFFF",
            surfaceColorHex = "#070809"
        )
        val goodResult = goodContrastTheme.checkContrast()
        assertFalse(goodResult.isWarning)
        assertTrue(goodResult.ratio > 4.5f)
    }

    @Test
    fun themeHorrorIndependence_absoluteDecoupling() = runBlocking {
        // Set horror level to ANOMALOUS (3)
        horrorPreferences.setHorrorLevel(HorrorLevel.ANOMALOUS)

        // Create and apply a custom theme with Sky environment
        val skyCustomTheme = VoidCustomTheme(
            id = "sky_custom_theme",
            name = "Sky Anomaly",
            environment = VisualTheme.SKY,
            accentColorHex = "#00FFFF"
        )
        customThemeRepository.saveTheme(skyCustomTheme)
        customThemeRepository.setActiveTheme("sky_custom_theme")

        // Assert theme applied
        assertEquals("sky_custom_theme", customThemeRepository.activeThemeId.value)
        assertEquals(VisualTheme.SKY, themePreferences.visualTheme)

        // Assert horror level remained unaffected!
        assertEquals(HorrorLevel.ANOMALOUS, horrorPreferences.horrorLevel.value)

        // Now modify horror to MAXIMUM (5)
        horrorPreferences.setHorrorLevel(HorrorLevel.MAXIMUM)

        // Assert theme remained unaffected!
        assertEquals("sky_custom_theme", customThemeRepository.activeThemeId.value)
    }

    @Test
    fun themeNavigationIndependence_neverModifiesNavigation() = runBlocking {
        modulePreferences.primaryEntryPoint = PrimaryEntryPoint.FEED

        val theme = VoidCustomTheme(id = "nav_test_theme", name = "Nav Preserved")
        customThemeRepository.saveTheme(theme)
        customThemeRepository.setActiveTheme("nav_test_theme")

        // Assert entry point in modulePreferences is untouched
        assertEquals(PrimaryEntryPoint.FEED, modulePreferences.primaryEntryPoint)
    }
}
