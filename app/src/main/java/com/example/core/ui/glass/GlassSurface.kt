package com.example.core.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes

/**
 * VOID Environmental Glass Surface
 *
 * Core glassmorphism primitive that provides:
 * - Controlled environmental translucency
 * - Subtle ambient light gradient across the glass surface
 * - Soft edge border definition
 * - Environmental tint absorption
 * - Interactive selected/pressed states with accessible ripples
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = LocalVoidShapes.current.card,
    backgroundColor: Color = LocalVoidColors.current.glassSurface,
    contentColor: Color = LocalVoidColors.current.primaryText,
    border: BorderStroke? = null,
    environmentalTint: Color = LocalVoidColors.current.environmentalTint,
    elevation: Dp = 0.dp,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Subtle atmospheric glass gradient with specular reflection at the top
    val glassBrush = remember(backgroundColor, environmentalTint, selected, isPressed, enabled) {
        val topSpecular = when {
            !enabled -> Color.Transparent
            isPressed -> Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.45f)
            colors.isDark -> Color.White.copy(alpha = 0.05f)
            else -> Color.White.copy(alpha = 0.35f)
        }
        val baseTint = if (selected) {
            colors.accent.copy(alpha = 0.15f)
        } else {
            environmentalTint.copy(alpha = 0.08f)
        }

        val baseAlpha = if (enabled) backgroundColor.alpha.coerceIn(0.2f, 1f) else (backgroundColor.alpha * 0.5f).coerceIn(0.1f, 1f)

        Brush.verticalGradient(
            0.0f to Color(
                red = (backgroundColor.red * 0.85f + topSpecular.red * 0.15f).coerceIn(0f, 1f),
                green = (backgroundColor.green * 0.85f + topSpecular.green * 0.15f).coerceIn(0f, 1f),
                blue = (backgroundColor.blue * 0.85f + topSpecular.blue * 0.15f).coerceIn(0f, 1f),
                alpha = (baseAlpha + 0.05f).coerceAtMost(1f)
            ),
            0.5f to backgroundColor.copy(alpha = (baseAlpha - 0.06f).coerceAtLeast(0.3f)),
            1.0f to Color(
                red = (backgroundColor.red * 0.9f + baseTint.red * 0.1f).coerceIn(0f, 1f),
                green = (backgroundColor.green * 0.9f + baseTint.green * 0.1f).coerceIn(0f, 1f),
                blue = (backgroundColor.blue * 0.9f + baseTint.blue * 0.1f).coerceIn(0f, 1f),
                alpha = baseAlpha
            )
        )
    }

    val activeBorder = border ?: when {
        !enabled -> borders.hairline
        selected -> borders.selected
        isPressed -> borders.accent
        else -> borders.subtle
    }

    val clickableModifier = if (onClick != null && enabled) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = colors.accentBright),
            onClick = onClick
        )
    } else {
        Modifier
    }

    val effectiveContentColor = if (enabled) contentColor else colors.mutedText

    val elevationModifier = if (elevation > 0.dp) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.background,
            spotColor = colors.backgroundSecondary
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(elevationModifier)
            .clip(shape)
            .background(glassBrush)
            .border(activeBorder, shape)
            .then(clickableModifier),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
            content()
        }
    }
}

/**
 * Convenience card surface adhering to VOID's medium rounded corner specification.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = LocalVoidShapes.current.card,
    backgroundColor: Color = LocalVoidColors.current.glassSurfaceElevated,
    contentColor: Color = LocalVoidColors.current.primaryText,
    border: BorderStroke? = null,
    elevation: Dp = 1.dp,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        backgroundColor = backgroundColor,
        contentColor = contentColor,
        border = border,
        elevation = elevation,
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        content = content
    )
}
