package com.example.core.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * VOID Glassmorphism Tokens
 *
 * Defines environmental glass characteristics:
 * - Controlled translucency
 * - Depth blur parameters
 * - Subtle border definition
 * - Environmental tinting ratios
 */
@Immutable
data class GlassTokens(
    val standardAlpha: Float = 0.80f,
    val elevatedAlpha: Float = 0.88f,
    val subtleAlpha: Float = 0.55f,
    val blurRadius: Dp = 20.dp,
    val subtleBlurRadius: Dp = 10.dp,
    val borderWidth: Dp = 1.dp,
    val borderAlpha: Float = 0.20f,
    val environmentalTintAlpha: Float = 0.12f,
    val elevationDp: Dp = 2.dp
)
