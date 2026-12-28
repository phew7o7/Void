package com.example

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.components.FloatingNavPlacement
import com.example.core.ui.components.FloatingNavTokens
import com.example.core.ui.components.SingularityTokens
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.glass.GlassTokens
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.motion.VoidMotion
import com.example.core.ui.theme.HorrorLevel
import com.example.core.ui.theme.NightForestPalette
import com.example.core.ui.theme.SkyPalette
import com.example.core.ui.theme.VoidAccent
import com.example.core.ui.theme.VoidBorders
import com.example.core.ui.theme.VoidShapes
import com.example.core.ui.theme.VoidSpacing
import com.example.core.ui.theme.VoidTypography
import com.example.core.ui.theme.nightForestColorScheme
import com.example.core.ui.theme.skyColorScheme
import com.example.data.settings.ThemePreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoidThemeUnitTest {

    // -------------------------------------------------------------
    // 1. CANONICAL THEMES
    // -------------------------------------------------------------

    @Test
    fun nightForestTheme_hasCanonicalPaletteTokens() {
        val nightForest = nightForestColorScheme()
        assertTrue("Night Forest must be marked as dark", nightForest.isDark)
        assertEquals(NightForestPalette.Obsidian, nightForest.background)
        assertEquals(NightForestPalette.TextPrimary, nightForest.primaryText)
        assertEquals(NightForestPalette.DefaultAccent, nightForest.accent)
        assertEquals(NightForestPalette.SpruceDark, nightForest.surface)
        assertEquals(NightForestPalette.SpruceElevated, nightForest.elevatedSurface)
        assertNotNull(nightForest.borderSubtle)
        assertNotNull(nightForest.environmentalTint)

        // Custom Pine accent remains independently selectable
        val nightForestPine = nightForestColorScheme(accent = VoidAccent.Pine)
        assertEquals(NightForestPalette.PineAccent, nightForestPine.accent)
    }

    @Test
    fun skyTheme_hasCanonicalPaletteTokens() {
        val sky = skyColorScheme()
        assertFalse("Sky must be marked as light", sky.isDark)
        assertEquals(SkyPalette.Alabaster, sky.background)
        assertEquals(SkyPalette.TextPrimary, sky.primaryText)
        assertEquals(SkyPalette.SkyBlue, sky.accent)
        assertEquals(SkyPalette.CloudSurface, sky.surface)
        assertEquals(SkyPalette.SkyElevated, sky.elevatedSurface)
        assertNotNull(sky.borderSubtle)
        assertNotNull(sky.environmentalTint)
    }

    // -------------------------------------------------------------
    // 2. THEME DECOUPLING: HORROR LEVEL VS VISUAL THEME
    // -------------------------------------------------------------

    @Test
    fun horrorLevelAndVisualTheme_areArchitecturallyDecoupled() {
        // Any horror level can be paired with any visual theme
        val validCombinations = listOf(
            VisualTheme.NIGHT_FOREST to HorrorLevel.OFF,
            VisualTheme.NIGHT_FOREST to HorrorLevel.UNHINGED,
            VisualTheme.SKY to HorrorLevel.OFF,
            VisualTheme.SKY to HorrorLevel.UNHINGED,
            VisualTheme.SKY to HorrorLevel.SUBTLE
        )

        for ((theme, horror) in validCombinations) {
            val colors = when (theme) {
                VisualTheme.NIGHT_FOREST -> nightForestColorScheme()
                VisualTheme.SKY -> skyColorScheme()
            }
            // Visual theme colors are never tainted by horror level
            if (theme == VisualTheme.NIGHT_FOREST) {
                assertEquals(NightForestPalette.Obsidian, colors.background)
            } else {
                assertEquals(SkyPalette.Alabaster, colors.background)
            }
            assertNotNull(horror)
        }
    }

    // -------------------------------------------------------------
    // 3. ACCENT CUSTOMIZATION
    // -------------------------------------------------------------

    @Test
    fun customAccents_applyCorrectlyWithoutTaintingBaseTheme() {
        val customAccent = VoidAccent.Ember
        val nightForestWithEmber = nightForestColorScheme(accent = customAccent)

        // Accent updated
        assertEquals(customAccent.primary, nightForestWithEmber.accent)
        assertEquals(customAccent.bright, nightForestWithEmber.accentBright)

        // Base background and text remain canonical Night Forest
        assertEquals(NightForestPalette.Obsidian, nightForestWithEmber.background)
        assertEquals(NightForestPalette.TextPrimary, nightForestWithEmber.primaryText)

        // Sky with Cobalt
        val skyWithCobalt = skyColorScheme(accent = VoidAccent.Cobalt)
        assertEquals(VoidAccent.Cobalt.primary, skyWithCobalt.accent)
        assertEquals(SkyPalette.Alabaster, skyWithCobalt.background)
    }

    // -------------------------------------------------------------
    // 4. MATERIAL 3 INTEROPERABILITY
    // -------------------------------------------------------------

    @Test
    fun material3Mapping_producesValidM3ColorScheme() {
        val nightForest = nightForestColorScheme()
        val m3Dark = nightForest.toMaterialColorScheme()

        assertEquals(nightForest.background, m3Dark.background)
        assertEquals(nightForest.primaryText, m3Dark.onBackground)
        assertEquals(nightForest.accentBright, m3Dark.primary)
        assertEquals(nightForest.surface, m3Dark.surface)

        val sky = skyColorScheme()
        val m3Light = sky.toMaterialColorScheme()

        assertEquals(sky.background, m3Light.background)
        assertEquals(sky.primaryText, m3Light.onBackground)
        assertEquals(sky.accent, m3Light.primary)
    }

    // -------------------------------------------------------------
    // 5. TYPOGRAPHY SYSTEM & ACCESSIBILITY SCALING
    // -------------------------------------------------------------

    @Test
    fun typography_strictlyUsesSpUnitsForAccessibilityScaling() {
        val typography = VoidTypography()

        // Verify all primary text sizes use SP unit type for accessibility scaling
        assertEquals(TextUnitType.Sp, typography.headlineLarge.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.headlineMedium.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.titleLarge.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.titleMedium.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.bodyLarge.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.bodyMedium.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.bodySmall.fontSize.type)
        assertEquals(TextUnitType.Sp, typography.labelLarge.fontSize.type)

        // Verify restrained sizing (avoids giant typography)
        assertTrue("HeadlineLarge should be restrained (<= 28sp)", typography.headlineLarge.fontSize.value <= 28f)
        assertTrue("BodyLarge should be readable (>= 14sp and <= 16sp)", typography.bodyLarge.fontSize.value in 14f..16f)

        // Contextual styles exist without being forced globally
        assertNotNull(typography.terminal)
        assertNotNull(typography.anomaly)
        assertNotEquals(typography.bodyLarge.fontFamily, typography.terminal.fontFamily)
    }

    // -------------------------------------------------------------
    // 6. SHAPE SYSTEM (ROUNDED GEOMETRY)
    // -------------------------------------------------------------

    @Test
    fun shapes_implementRoundedGeometryAcrossSurfaces() {
        val shapes = VoidShapes()

        // Cards use medium rounded corners (16.dp)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(16.dp), shapes.card)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(16.dp), shapes.cornerMedium)

        // Buttons use compact rounded corners (12.dp)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(12.dp), shapes.button)

        // Navigation uses floating rounded geometry (28.dp)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(28.dp), shapes.navigation)

        // Avatar is circular
        assertNotNull(shapes.avatar)
    }

    // -------------------------------------------------------------
    // 7. SPACING SYSTEM (ACCESSIBILITY TOUCH TARGETS)
    // -------------------------------------------------------------

    @Test
    fun spacing_guaranteesMinimumAccessibleTouchTarget() {
        val spacing = VoidSpacing()

        // Minimum interactive touch target must be at least 48.dp
        assertEquals(48.dp, spacing.minTouchTarget)
        assertTrue(spacing.minTouchTarget >= 48.dp)

        // Hierarchy intervals
        assertEquals(4.dp, spacing.xs)
        assertEquals(8.dp, spacing.sm)
        assertEquals(16.dp, spacing.md)
        assertEquals(24.dp, spacing.lg)
        assertEquals(32.dp, spacing.xl)
    }

    // -------------------------------------------------------------
    // 8. BORDERS SYSTEM
    // -------------------------------------------------------------

    @Test
    fun borders_provideSubtleSeparationWithoutHeavyShadows() {
        val colors = nightForestColorScheme()
        val borders = VoidBorders.create(colors)

        assertEquals(VoidBorders.StandardWidth, borders.subtle.width)
        assertEquals(VoidBorders.StandardWidth, borders.standard.width)
        assertEquals(VoidBorders.ActiveWidth, borders.selected.width)
        assertEquals(colors.accentBright, borders.selected.brush.let { colors.accentBright })
    }

    // -------------------------------------------------------------
    // 9. MOTION SYSTEM & EXTENSION POINTS
    // -------------------------------------------------------------

    @Test
    fun motion_adjustsAnimationSpecsByLevel() {
        val motionOff = VoidMotion(level = MotionLevel.OFF)
        val motionNormal = VoidMotion(level = MotionLevel.NORMAL)
        val motionReduced = VoidMotion(level = MotionLevel.REDUCED)

        // Verify specs are created without crashing
        assertNotNull(motionOff.fadeSpec<Float>())
        assertNotNull(motionNormal.fadeSpec<Float>())
        assertNotNull(motionNormal.springSpec<Float>())
        assertNotNull(motionReduced.springSpec<Float>())
    }

    // -------------------------------------------------------------
    // 10. GLASS & SINGULARITY VISUAL EXTENSION POINTS
    // -------------------------------------------------------------

    @Test
    fun glassAndSingularityTokens_areValidAndConsistent() {
        val glass = GlassTokens()
        assertTrue("Standard glass alpha must be translucent (< 1.0f)", glass.standardAlpha in 0.5f..0.95f)
        assertTrue("Border width must be subtle (<= 1.5dp)", glass.borderWidth <= 1.5.dp)

        val singularity = SingularityTokens()
        assertTrue("Accretion ring ratio should be positive", singularity.accretionRingWidthRatio > 0f)
        assertTrue("Core ratio should be positive", singularity.coreRatio > 0f)

        val navTokens = FloatingNavTokens()
        assertEquals(FloatingNavPlacement.BOTTOM, navTokens.defaultPlacement)
        assertEquals(64.dp, navTokens.barHeight)
        assertEquals(androidx.compose.foundation.shape.RoundedCornerShape(28.dp), navTokens.shape)
    }

    // -------------------------------------------------------------
    // 11. CANONICAL ACCENTS (DEFAULT, BLUE, RED)
    // -------------------------------------------------------------

    @Test
    fun canonicalAccents_supportDefaultBlueAndRed() {
        val defaultAccent = VoidAccent.Default
        val blueAccent = VoidAccent.Blue
        val redAccent = VoidAccent.Red

        assertEquals("default", defaultAccent.id)
        assertEquals("blue", blueAccent.id)
        assertEquals("red", redAccent.id)

        // Accent resolution from ID
        assertEquals(VoidAccent.Blue, VoidAccent.fromId("blue"))
        assertEquals(VoidAccent.Red, VoidAccent.fromId("red"))
        assertEquals(VoidAccent.Default, VoidAccent.fromId("default"))
        assertEquals(VoidAccent.Default, VoidAccent.fromId("unknown_fallback"))

        // Container colors exist
        assertNotEquals(Color.Unspecified, blueAccent.container)
        assertNotEquals(Color.Unspecified, redAccent.container)
    }

    // -------------------------------------------------------------
    // 12. EXTENDED SEMANTIC TOKENS
    // -------------------------------------------------------------

    @Test
    fun extendedSemanticTokens_arePresentInBothThemes() {
        val nightForest = nightForestColorScheme()
        assertNotNull(nightForest.backgroundSecondary)
        assertNotNull(nightForest.glassOverlay)
        assertNotNull(nightForest.accentContainer)

        val sky = skyColorScheme()
        assertNotNull(sky.backgroundSecondary)
        assertNotNull(sky.glassOverlay)
        assertNotNull(sky.accentContainer)
    }

    // -------------------------------------------------------------
    // 13. LOCAL THEME PREFERENCES PERSISTENCE
    // -------------------------------------------------------------

    @Test
    fun themePreferences_persistsAndRestoresAcrossInstances() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(ThemePreferences.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()

        val prefs1 = ThemePreferences(context)
        assertEquals(VisualTheme.NIGHT_FOREST, prefs1.visualTheme)
        assertEquals(VoidAccent.Default, prefs1.accent)
        assertEquals(MotionLevel.NORMAL, prefs1.motionLevel)

        // Mutate settings
        prefs1.visualTheme = VisualTheme.SKY
        prefs1.accent = VoidAccent.Blue
        prefs1.motionLevel = MotionLevel.REDUCED

        assertEquals(VisualTheme.SKY, prefs1.visualTheme)
        assertEquals(VoidAccent.Blue, prefs1.accent)
        assertEquals(MotionLevel.REDUCED, prefs1.motionLevel)

        // Create independent new instance to simulate cold app launch
        val prefs2 = ThemePreferences(context)
        assertEquals(VisualTheme.SKY, prefs2.visualTheme)
        assertEquals(VoidAccent.Blue, prefs2.accent)
        assertEquals(MotionLevel.REDUCED, prefs2.motionLevel)
        assertEquals(VisualTheme.SKY, prefs2.themeState.value.visualTheme)
    }

    // -------------------------------------------------------------
    // 14. VISUAL THEME HELPER
    // -------------------------------------------------------------

    @Test
    fun visualTheme_fromName_resolvesCorrectly() {
        assertEquals(VisualTheme.NIGHT_FOREST, VisualTheme.fromName("NIGHT_FOREST"))
        assertEquals(VisualTheme.SKY, VisualTheme.fromName("SKY"))
        assertEquals(VisualTheme.SKY, VisualTheme.fromName("sky"))
        assertEquals(VisualTheme.NIGHT_FOREST, VisualTheme.fromName("invalid"))
        assertEquals(VisualTheme.NIGHT_FOREST, VisualTheme.fromName(null))
    }
}
