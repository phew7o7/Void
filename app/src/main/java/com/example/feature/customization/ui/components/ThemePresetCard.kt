package com.example.feature.customization.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.customization.model.VoidCustomTheme
import com.example.feature.customization.model.parseHexColor

/**
 * Visual card displaying a canonical or user-created theme preset.
 */
@Composable
fun ThemePresetCard(
    theme: VoidCustomTheme,
    isActive: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current

    val bgColor = parseHexColor(theme.backgroundColorHex, colors.surface)
    val surfaceColor = parseHexColor(theme.surfaceColorHex, colors.surface)
    val accentColor = parseHexColor(theme.accentColorHex, colors.accent)
    val textColor = parseHexColor(theme.primaryTextColorHex, colors.primaryText)

    val cardBorder = if (isActive) {
        BorderStroke(2.dp, colors.accentBright)
    } else {
        borders.subtle
    }

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_card_${theme.id}"),
        shape = RoundedCornerShape(14.dp),
        border = cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Top Row: Title, Environment tag, and Active Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = theme.name,
                        color = colors.primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!theme.isCustom) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(colors.surface)
                                .border(BorderStroke(0.5.dp, colors.borderSubtle), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "CANONICAL",
                                color = colors.mutedText,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                if (isActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accentBright.copy(alpha = 0.2f))
                            .border(BorderStroke(1.dp, colors.accentBright), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.accentBright,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ACTIVE",
                                color = colors.accentBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtitle / Description
            Text(
                text = if (theme.description.isNotBlank()) theme.description else "Environment: ${theme.environment.name} • Density: ${theme.layoutDensity.displayName}",
                color = colors.secondaryText,
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Miniature Color Swatch Previews
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniColorCircle("BG", bgColor)
                    MiniColorCircle("Surface", surfaceColor)
                    MiniColorCircle("Accent", accentColor)
                    MiniColorCircle("Text", textColor)
                }

                // Action Buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Duplicate Action
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_duplicate_${theme.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Duplicate theme",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Edit Action (Always available, creates draft)
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("btn_edit_${theme.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit theme",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Delete Action (Only for custom themes, never for canonical)
                    if (theme.isCustom) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_delete_${theme.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete theme",
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Apply Action (if not already active)
                    if (!isActive) {
                        Button(
                            onClick = onApply,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("btn_apply_${theme.id}")
                        ) {
                            Text(text = "Apply", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniColorCircle(
    label: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(color)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), CircleShape)
    )
}
