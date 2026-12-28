package com.example.feature.customization.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import com.example.core.ui.theme.NightForestPalette
import com.example.core.ui.theme.SkyPalette
import com.example.core.ui.theme.VoidTheme
import com.example.feature.customization.model.VoidCustomTheme
import com.example.feature.customization.model.parseHexColor

/**
 * Real-time dynamic preview component showcasing actual VOID UI components
 * (glass surfaces, buttons, text hierarchy, navigation pills, and contrast indicators).
 */
@Composable
fun ThemeCreatorLivePreview(
    theme: VoidCustomTheme,
    modifier: Modifier = Modifier
) {
    val contrastResult = theme.checkContrast()
    val customColorScheme = theme.toVoidColorScheme()
    val bgColor = parseHexColor(theme.backgroundColorHex, NightForestPalette.Obsidian)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(
                BorderStroke((1.dp * theme.borderIntensity).coerceAtLeast(0.5.dp), customColorScheme.borderHighlight),
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
            .testTag("theme_creator_live_preview")
    ) {
        VoidTheme(
            visualTheme = theme.environment,
            customColorScheme = customColorScheme,
            layoutDensity = theme.layoutDensity,
            motionLevel = theme.motionLevel,
            enableEnvironmentalBackdrop = false
        ) {
            val colors = VoidTheme.colors
            val spacing = VoidTheme.spacing

            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Theme Title + Environment Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.25f))
                                .border(BorderStroke(1.dp, colors.accentBright), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "◈",
                                color = colors.accentBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = theme.name.ifBlank { "Untitled Theme" },
                            color = colors.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Environment Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accent.copy(alpha = 0.15f))
                            .border(BorderStroke(1.dp, colors.borderSubtle), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "ENV: ${theme.environment.name}",
                            color = colors.accentBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Accessibility Contrast Warning Banner
                if (contrastResult.isWarning) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.warning.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, colors.warning.copy(alpha = 0.4f)), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("contrast_warning_banner")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Accessibility contrast warning",
                                tint = colors.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = contrastResult.description,
                                color = colors.warning,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 1. Content Card using GlassSurface
                GlassSurface(
                    backgroundColor = colors.glassSurface,
                    border = BorderStroke(
                        (1.dp * theme.borderIntensity).coerceAtLeast(0.5.dp),
                        colors.borderSubtle
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardContentPadding)
                    ) {
                        Text(
                            text = "Sector Transmission Sample",
                            color = colors.primaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Observing real-time changes to primary surface, text hierarchy, glass opacity (${(theme.glassOpacity * 100).toInt()}%), and border intensity.",
                            color = colors.secondaryText,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Interactive Buttons Demo
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {},
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.primaryText
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("preview_primary_button")
                            ) {
                                Text(
                                    text = "Primary Action",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            OutlinedButton(
                                onClick = {},
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(
                                    text = "Secondary",
                                    fontSize = 11.5.sp,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Navigation Pill Element Demo
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.glassSurfaceElevated)
                        .border(BorderStroke(1.dp, colors.borderSubtle), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "World", color = colors.accentBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Dashboard", color = colors.mutedText, fontSize = 11.sp)
                        Text(text = "Feed", color = colors.mutedText, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
