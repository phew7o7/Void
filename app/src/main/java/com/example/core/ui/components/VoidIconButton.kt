package com.example.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes

/**
 * VOID Compact Rounded Icon Button
 *
 * Implements VOID's preference for icon-based compact controls with rounded geometry,
 * subtle borders, glass surfaces, and guaranteed 48.dp accessibility touch targets.
 */
@Composable
fun VoidIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    glass: Boolean = true,
    iconSize: Dp = 20.dp,
    tint: Color = if (selected) LocalVoidColors.current.accentBright else LocalVoidColors.current.primaryText
) {
    val colors = LocalVoidColors.current
    val shapes = LocalVoidShapes.current

    Box(
        modifier = modifier.minimumInteractiveComponentSize(),
        contentAlignment = Alignment.Center
    ) {
        if (glass) {
            GlassSurface(
                modifier = Modifier.size(40.dp),
                shape = shapes.button,
                backgroundColor = if (selected) colors.accent.copy(alpha = 0.25f) else colors.glassSurface,
                selected = selected,
                onClick = if (enabled) onClick else null
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) tint else colors.mutedText,
                    modifier = Modifier.size(iconSize)
                )
            }
        } else {
            IconButton(
                onClick = onClick,
                enabled = enabled,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (selected) colors.accent.copy(alpha = 0.2f) else Color.Transparent,
                    contentColor = tint
                ),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (enabled) tint else colors.mutedText,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}
