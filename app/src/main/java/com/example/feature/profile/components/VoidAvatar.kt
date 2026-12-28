package com.example.feature.profile.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.ui.theme.LocalVoidColors

/**
 * VOID Avatar Component
 *
 * Geometric avatar supporting extensible shapes (Circle, Hexagon, Rounded Square, etc.),
 * specular event-horizon boundary ring, and high-contrast initial / media rendering.
 */
@Composable
fun VoidAvatar(
    displayName: String,
    avatarUrl: String? = null,
    avatarShape: AvatarShape = AvatarShape.CIRCLE,
    size: Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val isDark = colors.isDark
    val shape = avatarShape.toShape()

    val specularBorder = BorderStroke(
        width = 1.5.dp,
        brush = Brush.sweepGradient(
            listOf(
                Color.White.copy(alpha = if (isDark) 0.85f else 0.45f),
                colors.accentBright,
                Color.White.copy(alpha = if (isDark) 0.85f else 0.45f)
            )
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (isDark) Color(0xFF14181A) else Color(0xFFE4E8EA))
            .border(specularBorder, shape)
            .semantics {
                role = Role.Image
                contentDescription = "Avatar of $displayName, ${avatarShape.label} format"
            },
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initial = (displayName.trim().firstOrNull() ?: 'V').uppercase()
            Text(
                text = initial,
                color = colors.primaryText,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
        }
    }
}
