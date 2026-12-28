package com.example.core.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ui.environment.EnvironmentalBackdrop
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.glass.GlassSurface

/**
 * VOID Reusable Theme Preview Component
 *
 * Displays a realistic miniature representation of:
 * - Theme Name
 * - Environmental atmosphere (Night Forest vs Sky)
 * - Glass surface appearance & borders
 * - Accent color manifestation
 * - Text hierarchy (Primary, Secondary, Muted)
 */
@Composable
fun ThemePreviewCard(
    visualTheme: VisualTheme,
    accent: VoidAccent = VoidAccent.Default,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewColors = when (visualTheme) {
        VisualTheme.NIGHT_FOREST -> nightForestColorScheme(accent)
        VisualTheme.SKY -> skyColorScheme(accent)
    }
    val shapes = LocalVoidShapes.current
    val borders = LocalVoidBorders.current

    val title = when (visualTheme) {
        VisualTheme.NIGHT_FOREST -> "Night Forest"
        VisualTheme.SKY -> "Sky"
    }

    val subtitle = when (visualTheme) {
        VisualTheme.NIGHT_FOREST -> "Obsidian & pine atmosphere"
        VisualTheme.SKY -> "Daylight & serene alabaster"
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(shapes.card)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = previewColors.accentBright),
                role = Role.RadioButton,
                onClick = onClick
            )
            .border(
                border = if (selected) BorderStroke(2.dp, previewColors.accentBright) else borders.subtle,
                shape = shapes.card
            )
    ) {
        // 1. Environmental backdrop
        EnvironmentalBackdrop(
            theme = visualTheme,
            modifier = Modifier.fillMaxWidth().height(150.dp)
        ) {
            // 2. Translucent Glass surface showcase
            Box(
                modifier = Modifier
                    .padding(14.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = shapes.cornerMedium,
                    backgroundColor = previewColors.glassSurfaceElevated,
                    contentColor = previewColors.primaryText,
                    border = if (selected) BorderStroke(1.dp, previewColors.accentBright) else borders.subtle
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Accent indicator dot
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(previewColors.accentBright)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = previewColors.primaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(previewColors.accentBright),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = if (previewColors.isDark) NightForestPalette.Obsidian else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = previewColors.secondaryText
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Text hierarchy demo
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Primary",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewColors.primaryText,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "• Secondary",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewColors.secondaryText
                            )
                            Text(
                                text = "• Muted",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewColors.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}
