package com.example.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Layout density presets for VOID.
 */
enum class LayoutDensity(val displayName: String, val description: String) {
    SPACIOUS("Spacious", "Generous breathing room and larger cards"),
    BALANCED("Balanced", "Balanced spatial layout for everyday comfort"),
    COMPACT("Compact", "Higher information density with tighter padding")
}

/**
 * VOID Centralized Spacing System
 *
 * Provides generous, consistent spacing tokens favoring uncluttered layouts
 * and accessible touch targets (48.dp minimum).
 */
@Immutable
data class VoidSpacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp,
    val xxl: Dp = 48.dp,
    val xxxl: Dp = 64.dp,
    // Minimum interactive component size per Android accessibility standards
    val minTouchTarget: Dp = 48.dp,
    // Standard horizontal and vertical screen margin
    val screenHorizontal: Dp = 20.dp,
    val screenVertical: Dp = 16.dp,
    // Content element gap
    val cardContentPadding: Dp = 16.dp,
    val itemSpacing: Dp = 12.dp
) {
    companion object {
        fun create(density: LayoutDensity = LayoutDensity.BALANCED): VoidSpacing {
            return when (density) {
                LayoutDensity.SPACIOUS -> VoidSpacing(
                    cardContentPadding = 20.dp,
                    itemSpacing = 16.dp,
                    screenHorizontal = 24.dp,
                    screenVertical = 20.dp
                )
                LayoutDensity.BALANCED -> VoidSpacing(
                    cardContentPadding = 16.dp,
                    itemSpacing = 12.dp,
                    screenHorizontal = 20.dp,
                    screenVertical = 16.dp
                )
                LayoutDensity.COMPACT -> VoidSpacing(
                    cardContentPadding = 12.dp,
                    itemSpacing = 8.dp,
                    screenHorizontal = 16.dp,
                    screenVertical = 12.dp
                )
            }
        }
    }
}

val LocalVoidSpacing = staticCompositionLocalOf { VoidSpacing() }
