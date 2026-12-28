package com.example.core.ui.glass

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes

/**
 * Modifier extension to easily apply VOID glassmorphism styling to existing layouts.
 */
@Composable
fun Modifier.glassEffect(
    shape: Shape = LocalVoidShapes.current.card,
    backgroundColor: Color = LocalVoidColors.current.glassSurface,
    border: BorderStroke? = null,
    alpha: Float = 0.82f
): Modifier {
    val activeBorder = border ?: LocalVoidBorders.current.subtle
    return this
        .clip(shape)
        .background(backgroundColor.copy(alpha = alpha))
        .border(activeBorder, shape)
}
