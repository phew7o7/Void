package com.example.core.ui.environment

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.LocalHorrorState
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.NightForestPalette
import com.example.core.ui.theme.SkyPalette
import kotlin.math.sin

/**
 * VOID Environmental Architecture
 *
 * Provides extensible background atmospheres for canonical themes:
 * - NIGHT FOREST: Deep obsidian base, restrained pine/mist ambiance, subtle silhouettes, faint starlight particles
 * - SKY: Soft alabaster daylight base, atmospheric cyan skylight, subtle drifting cloud forms
 *
 * Adheres strictly to VOID Motion System:
 * - OFF: completely static rendering (0 overhead, optimal for battery/accessibility)
 * - REDUCED: minimal oscillation amplitude
 * - NORMAL: intended calm ambient breathing and drift
 * - ENHANCED: slightly more expressive environmental depth
 */
enum class VisualTheme {
    NIGHT_FOREST,
    SKY;

    companion object {
        fun fromName(name: String?): VisualTheme {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NIGHT_FOREST
        }
    }
}

@Immutable
data class EnvironmentState(
    val visualTheme: VisualTheme = VisualTheme.NIGHT_FOREST,
    val atmosphereEnabled: Boolean = true,
    val ambientIntensity: Float = 1.0f
)

val LocalVoidEnvironment = staticCompositionLocalOf { EnvironmentState() }

@Composable
fun EnvironmentalBackdrop(
    modifier: Modifier = Modifier,
    theme: VisualTheme = VisualTheme.NIGHT_FOREST,
    content: @Composable () -> Unit
) {
    val motion = LocalVoidMotion.current
    val horrorState = LocalHorrorState.current
    val horrorFactor = horrorState.distortionFactor

    // Environmental movement adheres strictly to MotionLevel
    val phase = if (motion.level == MotionLevel.OFF) {
        0f
    } else {
        val durationMs = when (motion.level) {
            MotionLevel.REDUCED -> 24000
            MotionLevel.NORMAL -> 18000
            MotionLevel.ENHANCED -> 12000
            MotionLevel.OFF -> 100000
        }
        val infiniteTransition = rememberInfiniteTransition(label = "AtmosphereDrift")
        val animatedPhase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "EnvironmentPhase"
        )
        animatedPhase
    }

    val motionFactor = when (motion.level) {
        MotionLevel.OFF -> 0f
        MotionLevel.REDUCED -> 0.35f
        MotionLevel.NORMAL -> 1.0f
        MotionLevel.ENHANCED -> 1.6f
    }

    // Static particle coordinates for Night Forest
    val particleOffsets = remember {
        listOf(
            0.18f to 0.12f,
            0.78f to 0.18f,
            0.42f to 0.28f,
            0.88f to 0.36f,
            0.24f to 0.44f,
            0.64f to 0.52f
        )
    }

    val ridgePath = remember { Path() }

    val backgroundModifier = when (theme) {
        VisualTheme.NIGHT_FOREST -> {
            Modifier.drawBehind {
                val width = size.width
                val height = size.height

                // 1. Base deep nocturnal blackness
                drawRect(NightForestPalette.Obsidian)

                // 2. Extremely faint cool moonlight glow at top (subtle, non-green)
                val pulseRadius = height * (0.65f + 0.05f * sin(phase) * motionFactor)
                val moonlightAlpha = (0.035f + 0.015f * horrorFactor).coerceIn(0.035f, 0.08f)
                val moonlightGlow = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD6DFE8).copy(alpha = moonlightAlpha),
                        NightForestPalette.MistBlue.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.5f, -height * 0.05f),
                    radius = pulseRadius
                )
                drawRect(moonlightGlow)

                // 3. Faint starlight filtering through canopy
                particleOffsets.forEachIndexed { index, (relX, relY) ->
                    val particlePhase = phase + index * 1.05f
                    val particleAlpha = 0.20f + 0.15f * sin(particlePhase) * motionFactor
                    drawCircle(
                        color = Color.White.copy(alpha = particleAlpha.coerceIn(0.08f, 0.40f)),
                        radius = (1.5f + (index % 2) * 0.8f).coerceAtLeast(1f),
                        center = Offset(width * relX, height * relY)
                    )
                }

                // 4. Distant nocturnal tree canopy / ridge silhouette at the bottom
                ridgePath.rewind()
                ridgePath.moveTo(0f, height)
                ridgePath.lineTo(0f, height * 0.86f)
                ridgePath.cubicTo(
                    width * 0.3f, height * 0.83f,
                    width * 0.65f, height * 0.89f,
                    width, height * 0.84f
                )
                ridgePath.lineTo(width, height)
                ridgePath.close()
                drawPath(
                    path = ridgePath,
                    color = Color(0xFF0A0D0B).copy(alpha = 0.55f)
                )

                // 5. Very subtle distant nocturnal ground mist at bottom
                val mistAlpha = (0.20f + 0.08f * horrorFactor).coerceIn(0.20f, 0.35f)
                val mistGlow = Brush.radialGradient(
                    colors = listOf(
                        NightForestPalette.SpruceDark.copy(alpha = mistAlpha),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.8f, height),
                    radius = width * 0.95f
                )
                drawRect(mistGlow)
            }
        }
        VisualTheme.SKY -> {
            Modifier.drawBehind {
                val width = size.width
                val height = size.height

                // 1. Base airy daylight alabaster
                drawRect(SkyPalette.Alabaster)

                // 2. Soft atmospheric cyan skylight at top
                val cyanAlpha = (0.16f + 0.04f * horrorFactor).coerceIn(0.16f, 0.25f)
                val skyGlow = Brush.radialGradient(
                    colors = listOf(
                        SkyPalette.DaylightCyan.copy(alpha = cyanAlpha),
                        SkyPalette.SkyBlue.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.45f, 0f),
                    radius = height * 0.70f
                )
                drawRect(skyGlow)

                // 3. Subtle drifting cloud forms
                val cloudDriftX = (sin(phase) * 24f * motionFactor)
                val cloud1 = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        SkyPalette.SkyElevated.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.25f + cloudDriftX, height * 0.22f),
                    radius = width * 0.55f
                )
                drawRect(cloud1)

                val cloud2 = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.80f - cloudDriftX * 0.7f, height * 0.40f),
                    radius = width * 0.65f
                )
                drawRect(cloud2)

                // 4. Subtle warm cloud horizon gradient
                val cloudHorizon = Brush.verticalGradient(
                    0.72f to Color.Transparent,
                    1.0f to SkyPalette.SkyElevated.copy(alpha = 0.55f)
                )
                drawRect(cloudHorizon)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backgroundModifier)
    ) {
        content()
    }
}
