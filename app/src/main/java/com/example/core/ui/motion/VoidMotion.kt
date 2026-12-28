package com.example.core.ui.motion

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * VOID Centralized Motion System Foundation
 *
 * Provides architectural extension points for animation intensity and specifications:
 * - OFF: Disables animations for accessibility and instant performance
 * - REDUCED: Minimal fade/snap transitions without spatial displacement
 * - NORMAL: Default smooth, physics-inspired spring and fade curves
 * - ENHANCED: Expressive spatial physics and subtle ambient oscillation
 */
enum class MotionLevel {
    OFF,
    REDUCED,
    NORMAL,
    ENHANCED
}

@Immutable
data class VoidMotion(
    val level: MotionLevel = MotionLevel.NORMAL,
    val durationFastMs: Int = 150,
    val durationNormalMs: Int = 260,
    val durationSlowMs: Int = 400,
    val durationAmbientMs: Int = 2400
) {
    /**
     * Standard fade animation spec based on current motion level.
     */
    fun <T> fadeSpec(): FiniteAnimationSpec<T> {
        return when (level) {
            MotionLevel.OFF -> snap()
            MotionLevel.REDUCED -> tween(durationMillis = 100, easing = LinearEasing)
            MotionLevel.NORMAL -> tween(durationMillis = durationNormalMs, easing = FastOutSlowInEasing)
            MotionLevel.ENHANCED -> tween(durationMillis = durationSlowMs, easing = FastOutSlowInEasing)
        }
    }

    /**
     * Physics-based spring spec for surfaces, cards, and interactive elements.
     */
    fun <T> springSpec(): AnimationSpec<T> {
        return when (level) {
            MotionLevel.OFF -> snap()
            MotionLevel.REDUCED -> tween(durationMillis = durationFastMs, easing = FastOutSlowInEasing)
            MotionLevel.NORMAL -> spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
            MotionLevel.ENHANCED -> spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow
            )
        }
    }

    /**
     * Spatial translation / expansion spec.
     */
    fun <T> spatialSpec(): AnimationSpec<T> {
        return when (level) {
            MotionLevel.OFF -> snap()
            MotionLevel.REDUCED -> tween(durationMillis = durationFastMs)
            MotionLevel.NORMAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
            MotionLevel.ENHANCED -> spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        }
    }

    /**
     * Finite spatial animation spec for AnimatedVisibility, animateContentSize, and list placement.
     */
    fun <T> finiteSpatialSpec(): FiniteAnimationSpec<T> {
        return when (level) {
            MotionLevel.OFF -> snap()
            MotionLevel.REDUCED -> tween(durationMillis = durationFastMs, easing = FastOutSlowInEasing)
            MotionLevel.NORMAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
            MotionLevel.ENHANCED -> spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        }
    }
}

val LocalVoidMotion = staticCompositionLocalOf { VoidMotion() }
