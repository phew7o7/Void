package com.example.core.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * VOID Floating Navigation Specifications & Extension Point
 *
 * Prepares the architectural tokens for the future floating glass navigation bar:
 * - Floating rounded geometry
 * - Translucent glass surface parameters
 * - Responsive support for bottom bar and side rail placement
 */
enum class FloatingNavPlacement {
    BOTTOM,
    SIDE_RAIL
}

@Immutable
data class FloatingNavTokens(
    val barHeight: Dp = 64.dp,
    val floatingMarginBottom: Dp = 16.dp,
    val floatingMarginHorizontal: Dp = 24.dp,
    val shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    val activePillShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    val glassAlpha: Float = 0.88f,
    val defaultPlacement: FloatingNavPlacement = FloatingNavPlacement.BOTTOM
)
