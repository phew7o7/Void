package com.example.core.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * VOID Centralized Border System
 *
 * Implements subtle surface separation and borders rather than relying heavily on shadows.
 * Supports theme customization, accent tinting, and interactive states.
 */
@Immutable
data class VoidBorders(
    val hairline: BorderStroke,
    val subtle: BorderStroke,
    val standard: BorderStroke,
    val accent: BorderStroke,
    val selected: BorderStroke,
    val focused: BorderStroke
) {
    companion object {
        val HairlineWidth: Dp = 0.5.dp
        val StandardWidth: Dp = 1.dp
        val StateWidth: Dp = 1.5.dp
        val ActiveWidth: Dp = 2.dp

        fun create(
            colors: VoidColorScheme,
            hairlineWidth: Dp = HairlineWidth,
            standardWidth: Dp = StandardWidth,
            activeWidth: Dp = ActiveWidth,
            intensityMultiplier: Float = 1.0f
        ): VoidBorders {
            val mult = intensityMultiplier.coerceIn(0.4f, 2.0f)
            val hairlineColor = colors.borderSubtle.copy(alpha = (colors.borderSubtle.alpha * 0.5f * mult).coerceIn(0.05f, 1f))
            val subtleColor = colors.borderSubtle.copy(alpha = (colors.borderSubtle.alpha * mult).coerceIn(0.1f, 1f))
            val standardColor = colors.border.copy(alpha = (colors.border.alpha * mult).coerceIn(0.1f, 1f))
            val accentColor = colors.borderHighlight.copy(alpha = (colors.borderHighlight.alpha * mult).coerceIn(0.1f, 1f))
            val scaledWidth = (standardWidth * mult.coerceIn(0.8f, 1.4f))

            return VoidBorders(
                hairline = BorderStroke(hairlineWidth, hairlineColor),
                subtle = BorderStroke(scaledWidth, subtleColor),
                standard = BorderStroke(scaledWidth, standardColor),
                accent = BorderStroke(scaledWidth, accentColor),
                selected = BorderStroke(activeWidth, colors.accentBright),
                focused = BorderStroke(activeWidth, colors.accentBright)
            )
        }

        /**
         * Dynamic border factory for custom alpha or tint.
         */
        fun custom(width: Dp, color: Color): BorderStroke = BorderStroke(width, color)
    }
}

val LocalVoidBorders = staticCompositionLocalOf {
    VoidBorders.create(nightForestColorScheme())
}
