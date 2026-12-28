package com.example.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LocalVoidColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * VOID Singularity / Black-Hole Visual Language
 *
 * Establishes the foundational design tokens and visual primitives for VOID's
 * signature black-hole spatial interactions (loading, transitions, collapse, achievements).
 * Note: This is an aesthetic spatial concept, independent of horror.
 */
@Immutable
data class SingularityTokens(
    val coreRatio: Float = 0.35f,
    val accretionRingWidthRatio: Float = 0.15f,
    val horizonGlowAlpha: Float = 0.45f,
    val eventHorizonBorderWidth: Dp = 1.dp
)

/**
 * Reusable Singularity indicator primitive.
 * Displays a dark event-horizon core with a luminous accretion disk and rotating particle.
 */
@Composable
fun SingularityIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tokens: SingularityTokens = SingularityTokens(),
    coreColor: Color = LocalVoidColors.current.background,
    accentColor: Color = LocalVoidColors.current.accentBright
) {
    val motion = LocalVoidMotion.current

    val infiniteTransition = rememberInfiniteTransition(label = "SingularityRotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (motion.level == MotionLevel.OFF) 100000 else 3200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "OrbitAngle"
    )

    Canvas(modifier = modifier.size(size)) {
        val center = Offset(size.toPx() / 2f, size.toPx() / 2f)
        val outerRadius = (size.toPx() / 2f) * 0.9f
        val coreRadius = outerRadius * tokens.coreRatio

        // 1. Accretion disk ambient glow
        val accretionBrush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = tokens.horizonGlowAlpha),
                accentColor.copy(alpha = tokens.horizonGlowAlpha * 0.4f),
                Color.Transparent
            ),
            center = center,
            radius = outerRadius
        )
        drawCircle(
            brush = accretionBrush,
            radius = outerRadius,
            center = center
        )

        // 2. Gravitational event horizon (Inner black core)
        drawCircle(
            color = coreColor,
            radius = coreRadius,
            center = center
        )

        // 3. Event horizon boundary line
        drawCircle(
            color = accentColor.copy(alpha = 0.5f),
            radius = coreRadius,
            center = center,
            style = Stroke(width = tokens.eventHorizonBorderWidth.toPx())
        )

        // 4. Orbiting particle along accretion boundary (if motion enabled)
        if (motion.level != MotionLevel.OFF) {
            val angleRad = Math.toRadians(rotation.toDouble())
            val orbitRadius = (coreRadius + outerRadius) * 0.5f
            val particlePos = Offset(
                x = center.x + (orbitRadius * cos(angleRad)).toFloat(),
                y = center.y + (orbitRadius * sin(angleRad)).toFloat()
            )
            drawCircle(
                color = accentColor,
                radius = 2.5.dp.toPx(),
                center = particlePos
            )
        }
    }
}
