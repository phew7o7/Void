package com.example

import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorEffect
import com.example.core.ui.horror.HorrorEngine
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.LanguageContext
import com.example.core.ui.horror.VoidLanguageSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HorrorFoundationUnitTest {

    @Test
    fun horrorLevel_valuesAndProgression() {
        assertEquals(0, HorrorLevel.NORMAL.value)
        assertEquals(1, HorrorLevel.SUBTLE.value)
        assertEquals(2, HorrorLevel.UNEASY.value)
        assertEquals(3, HorrorLevel.ANOMALOUS.value)
        assertEquals(4, HorrorLevel.DEEP.value)
        assertEquals(5, HorrorLevel.MAXIMUM.value)

        assertEquals(HorrorLevel.NORMAL, HorrorLevel.fromValue(0))
        assertEquals(HorrorLevel.MAXIMUM, HorrorLevel.fromValue(5))
        assertEquals(HorrorLevel.NORMAL, HorrorLevel.fromValue(-1)) // default fallback
        assertEquals(HorrorLevel.NORMAL, HorrorLevel.fromValue(99)) // default fallback

        assertTrue(HorrorLevel.MAXIMUM.isAtLeast(HorrorLevel.DEEP))
        assertTrue(HorrorLevel.DEEP.isAtLeast(HorrorLevel.NORMAL))
        assertFalse(HorrorLevel.SUBTLE.isAtLeast(HorrorLevel.ANOMALOUS))
    }

    @Test
    fun safeEffectBoundaries_levelZeroStrictlyRejectsAllEffects() {
        val engine = HorrorEngine()
        assertEquals(HorrorLevel.NORMAL, engine.state.value.level)

        val subtleEffect = HorrorEffect.EnvironmentalModifier(
            id = "test_subtle",
            minimumLevel = HorrorLevel.SUBTLE
        )
        val deepEffect = HorrorEffect.LoreFragment(
            id = "test_lore",
            minimumLevel = HorrorLevel.DEEP,
            title = "Test Lore",
            textSnippet = "Fragment",
            sectorOrigin = "Origin"
        )

        // At Level 0, all horror effects are strictly prohibited
        assertFalse(engine.isEffectPermitted(subtleEffect))
        assertFalse(engine.isEffectPermitted(deepEffect))

        // Trigger evaluation at Level 0 returns empty list
        val triggered = engine.evaluateTrigger(HorrorTrigger.OnScreenEnter("feed"))
        assertTrue(triggered.isEmpty())
    }

    @Test
    fun safeEffectBoundaries_permitsEffectsOnlyWhenLevelSufficient() {
        val engine = HorrorEngine()
        engine.updateLevel(HorrorLevel.UNEASY) // Level 2

        val subtleEffect = HorrorEffect.EnvironmentalModifier(
            id = "test_subtle",
            minimumLevel = HorrorLevel.SUBTLE // Level 1
        )
        val deepEffect = HorrorEffect.LoreFragment(
            id = "test_lore",
            minimumLevel = HorrorLevel.DEEP, // Level 4
            title = "Test Lore",
            textSnippet = "Fragment",
            sectorOrigin = "Origin"
        )

        assertTrue(engine.isEffectPermitted(subtleEffect))
        assertFalse(engine.isEffectPermitted(deepEffect))

        // Level up to DEEP
        engine.updateLevel(HorrorLevel.DEEP)
        assertTrue(engine.isEffectPermitted(deepEffect))
    }

    @Test
    fun horrorEngine_distortionFactorScaling() {
        assertEquals(0.0f, HorrorEngine.calculateDistortionFactor(HorrorLevel.NORMAL), 0.001f)
        assertEquals(0.15f, HorrorEngine.calculateDistortionFactor(HorrorLevel.SUBTLE), 0.001f)
        assertEquals(0.35f, HorrorEngine.calculateDistortionFactor(HorrorLevel.UNEASY), 0.001f)
        assertEquals(0.60f, HorrorEngine.calculateDistortionFactor(HorrorLevel.ANOMALOUS), 0.001f)
        assertEquals(0.82f, HorrorEngine.calculateDistortionFactor(HorrorLevel.DEEP), 0.001f)
        assertEquals(1.0f, HorrorEngine.calculateDistortionFactor(HorrorLevel.MAXIMUM), 0.001f)
    }

    @Test
    fun horrorEngine_deterministicTriggerEvaluation() {
        val engine = HorrorEngine()
        engine.updateLevel(HorrorLevel.ANOMALOUS) // Level 3

        // Screen enter trigger
        val screenEffects = engine.evaluateTrigger(HorrorTrigger.OnScreenEnter("dashboard"))
        assertEquals(1, screenEffects.size)
        assertTrue(screenEffects.first() is HorrorEffect.EnvironmentalModifier)

        // Lore discovery trigger
        val loreEffects = engine.evaluateTrigger(HorrorTrigger.LoreDiscovery("frag_01"))
        assertEquals(1, loreEffects.size)
        assertTrue(loreEffects.first() is HorrorEffect.LoreFragment)
        val frag = loreEffects.first() as HorrorEffect.LoreFragment
        assertNotNull(frag.textSnippet)
        assertTrue(frag.textSnippet.isNotEmpty())

        // Deterministic environmental evaluation with seed
        val randEffectsPass = engine.evaluateTrigger(HorrorTrigger.RandomizedEnvironmental(rate = 1.0f, evaluationSeed = 100L))
        assertEquals(1, randEffectsPass.size)

        val randEffectsFail = engine.evaluateTrigger(HorrorTrigger.RandomizedEnvironmental(rate = 0.0f, evaluationSeed = 100L))
        assertTrue(randEffectsFail.isEmpty())
    }

    @Test
    fun voidLanguageSystem_levelZeroProducesNormalPhrases() {
        val normalLoading = VoidLanguageSystem.getPhrase(LanguageContext.LOADING, HorrorLevel.NORMAL, "Loading...")
        assertEquals("Loading...", normalLoading)

        val normalEmpty = VoidLanguageSystem.getPhrase(LanguageContext.EMPTY, HorrorLevel.NORMAL, "Nothing here yet.")
        assertEquals("Nothing here yet.", normalEmpty)

        val normalError = VoidLanguageSystem.getPhrase(LanguageContext.ERROR, HorrorLevel.NORMAL, "Error occurred.")
        assertEquals("Error occurred.", normalError)

        val normalSuccess = VoidLanguageSystem.getPhrase(LanguageContext.SUCCESS, HorrorLevel.NORMAL, "Saved.")
        assertEquals("Saved.", normalSuccess)
    }

    @Test
    fun voidLanguageSystem_progressiveLanguageAdaptation() {
        val l1Loading = VoidLanguageSystem.getPhrase(LanguageContext.LOADING, HorrorLevel.SUBTLE)
        val l2Loading = VoidLanguageSystem.getPhrase(LanguageContext.LOADING, HorrorLevel.UNEASY)
        val l3Loading = VoidLanguageSystem.getPhrase(LanguageContext.LOADING, HorrorLevel.ANOMALOUS)
        val l4Loading = VoidLanguageSystem.getPhrase(LanguageContext.LOADING, HorrorLevel.DEEP)
        val l5Loading = VoidLanguageSystem.getPhrase(LanguageContext.LOADING, HorrorLevel.MAXIMUM)

        assertTrue(l1Loading.isNotBlank())
        assertTrue(l2Loading.isNotBlank())
        assertTrue(l3Loading.isNotBlank())
        assertTrue(l4Loading.isNotBlank())
        assertTrue(l5Loading.isNotBlank())

        assertEquals("Attuning frequencies...", l1Loading)
        assertEquals("Synchronizing sector...", l2Loading)
        assertEquals("Resolving spatial harmonics...", l3Loading)
        assertEquals("Reconstructing local matrix...", l4Loading)
        assertEquals("Interrogating the expanse...", l5Loading)
    }

    @Test
    fun themeAndHorrorIndependence_allCombinationsValid() {
        val themes = listOf(VisualTheme.NIGHT_FOREST, VisualTheme.SKY)
        val levels = HorrorLevel.entries

        for (theme in themes) {
            for (level in levels) {
                // Verify combination validity
                assertNotNull(theme)
                assertNotNull(level)
                val distortion = HorrorEngine.calculateDistortionFactor(level)
                assertTrue(distortion in 0.0f..1.0f)
            }
        }
    }
}
