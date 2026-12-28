package com.example.core.ui.horror

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.settings.HorrorPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

/**
 * Immutable State of the active Horror & Reality-Layer Engine
 */
@Immutable
data class HorrorState(
    val level: HorrorLevel = HorrorLevel.NORMAL,
    val distortionFactor: Float = 0.0f,
    val activeSeed: Long = 42L
)

/**
 * Central Horror & Reality-Layer Engine
 *
 * Provides centralized orchestration of atmospheric distortions, language adaptations,
 * and safe effect evaluation.
 *
 * Enforces Safe Effect Boundaries:
 * - NO data deletion or mutation
 * - NO navigation entrapment
 * - NO destructive operations
 * - NO simulated notifications impersonating OS alerts
 */
class HorrorEngine(
    private val preferences: HorrorPreferences? = null
) {
    private val _state = MutableStateFlow(
        HorrorState(
            level = preferences?.horrorLevel?.value ?: HorrorLevel.NORMAL,
            distortionFactor = calculateDistortionFactor(preferences?.horrorLevel?.value ?: HorrorLevel.NORMAL)
        )
    )
    val state: StateFlow<HorrorState> = _state.asStateFlow()

    fun updateLevel(newLevel: HorrorLevel) {
        preferences?.setHorrorLevel(newLevel)
        _state.value = _state.value.copy(
            level = newLevel,
            distortionFactor = calculateDistortionFactor(newLevel)
        )
    }

    /**
     * Safe Boundary Check:
     * Confirms whether an effect is safe to render in the UI.
     */
    fun isEffectPermitted(effect: HorrorEffect): Boolean {
        // Safe Boundary Guarantee: Level 0 always rejects all horror effects
        if (_state.value.level == HorrorLevel.NORMAL) return false

        // Check if current level is at least the effect's minimum required level
        return _state.value.level.isAtLeast(effect.minimumLevel)
    }

    /**
     * Deterministic Trigger Evaluation
     * Evaluates a trigger and returns appropriate effects strictly respecting boundaries.
     */
    fun evaluateTrigger(trigger: HorrorTrigger): List<HorrorEffect> {
        val currentLevel = _state.value.level
        if (currentLevel == HorrorLevel.NORMAL) return emptyList()

        return when (trigger) {
            is HorrorTrigger.OnScreenEnter -> {
                if (currentLevel.isAtLeast(HorrorLevel.UNEASY)) {
                    listOf(
                        HorrorEffect.EnvironmentalModifier(
                            id = "screen_enter_env_${trigger.route}",
                            minimumLevel = HorrorLevel.UNEASY,
                            mistDensityMultiplier = 1.0f + (currentLevel.value * 0.1f),
                            atmosphericShimmer = currentLevel.value * 0.05f
                        )
                    )
                } else emptyList()
            }

            is HorrorTrigger.RandomizedEnvironmental -> {
                // Deterministic pseudo-random evaluation using fixed seed
                val rng = Random(trigger.evaluationSeed)
                if (rng.nextFloat() <= trigger.rate && currentLevel.isAtLeast(HorrorLevel.SUBTLE)) {
                    listOf(
                        HorrorEffect.EnvironmentalModifier(
                            id = "rand_env_${trigger.evaluationSeed}",
                            minimumLevel = HorrorLevel.SUBTLE,
                            atmosphericShimmer = currentLevel.value * 0.04f,
                            moonHueShift = currentLevel.value * 0.02f
                        )
                    )
                } else emptyList()
            }

            is HorrorTrigger.LoreDiscovery -> {
                if (currentLevel.isAtLeast(HorrorLevel.ANOMALOUS)) {
                    listOf(
                        HorrorEffect.LoreFragment(
                            id = "lore_${trigger.fragmentId}",
                            minimumLevel = HorrorLevel.ANOMALOUS,
                            title = "Telemetry Archive // Fragment",
                            textSnippet = VoidLanguageSystem.getPhrase(LanguageContext.LORE, currentLevel),
                            sectorOrigin = "Sector 0 // Genesis"
                        )
                    )
                } else emptyList()
            }

            else -> emptyList()
        }
    }

    companion object {
        fun calculateDistortionFactor(level: HorrorLevel): Float {
            return when (level) {
                HorrorLevel.NORMAL -> 0.0f
                HorrorLevel.SUBTLE -> 0.15f
                HorrorLevel.UNEASY -> 0.35f
                HorrorLevel.ANOMALOUS -> 0.60f
                HorrorLevel.DEEP -> 0.82f
                HorrorLevel.MAXIMUM -> 1.0f
            }
        }
    }
}

val LocalHorrorEngine = staticCompositionLocalOf { HorrorEngine() }
val LocalHorrorState = staticCompositionLocalOf { HorrorState() }
val LocalAnomalyManager = staticCompositionLocalOf<com.example.core.ui.horror.anomaly.AnomalyManager?> { null }

@Composable
fun ProvideHorrorEngine(
    engine: HorrorEngine,
    anomalyManager: com.example.core.ui.horror.anomaly.AnomalyManager? = null,
    content: @Composable () -> Unit
) {
    val horrorState by engine.state.collectAsState()
    CompositionLocalProvider(
        LocalHorrorEngine provides engine,
        LocalHorrorState provides horrorState,
        LocalAnomalyManager provides anomalyManager
    ) {
        content()
    }
}
