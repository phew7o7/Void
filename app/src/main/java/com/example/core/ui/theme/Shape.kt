package com.example.core.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * VOID Centralized Shape System
 *
 * Implements rounded geometry across all normal UI surfaces:
 * - Cards: Medium rounded corners (16.dp)
 * - Buttons: Compact rounded shapes (12.dp)
 * - Navigation: Floating pill geometry (28.dp)
 * - Dialogs: Soft rounded overlays (20.dp)
 * - Avatars: Circular (CircleShape)
 */
@Immutable
data class VoidShapes(
    val cornerExtraSmall: RoundedCornerShape = RoundedCornerShape(4.dp),
    val cornerSmall: RoundedCornerShape = RoundedCornerShape(8.dp),
    val cornerMedium: RoundedCornerShape = RoundedCornerShape(16.dp),
    val cornerLarge: RoundedCornerShape = RoundedCornerShape(24.dp),
    val cornerExtraLarge: RoundedCornerShape = RoundedCornerShape(32.dp),

    // Semantic component shapes
    val card: RoundedCornerShape = RoundedCornerShape(16.dp),
    val button: RoundedCornerShape = RoundedCornerShape(12.dp),
    val buttonCompact: RoundedCornerShape = RoundedCornerShape(10.dp),
    val navigation: RoundedCornerShape = RoundedCornerShape(28.dp),
    val dialog: RoundedCornerShape = RoundedCornerShape(20.dp),
    val chip: RoundedCornerShape = RoundedCornerShape(10.dp),
    val inputField: RoundedCornerShape = RoundedCornerShape(14.dp),
    val avatar: Shape = CircleShape,
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50)
) {
    /**
     * Converts to Material 3 Shapes so standard M3 components align with VOID geometry.
     */
    fun toMaterialShapes(): Shapes {
        return Shapes(
            extraSmall = cornerExtraSmall,
            small = cornerSmall,
            medium = cornerMedium,
            large = cornerLarge,
            extraLarge = cornerExtraLarge
        )
    }
}

val LocalVoidShapes = staticCompositionLocalOf { VoidShapes() }
