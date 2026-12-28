package com.example.feature.customization.ui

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.VoidAccent
import com.example.data.settings.PrimaryEntryPoint
import com.example.feature.customization.model.CustomizationCategory
import com.example.feature.customization.model.CustomizationStudioState

@Composable
fun StudioCategoryControls(
    state: CustomizationStudioState,
    onSelectVisualTheme: (VisualTheme) -> Unit,
    onSelectAccent: (VoidAccent) -> Unit,
    onSelectMotionLevel: (MotionLevel) -> Unit,
    onSelectLayoutDensity: (LayoutDensity) -> Unit,
    onSelectPrimaryEntryPoint: (PrimaryEntryPoint) -> Unit,
    onSelectHorrorLevel: (HorrorLevel) -> Unit,
    onUpdateGlassOpacity: (Float) -> Unit,
    onUpdateBorderIntensity: (Float) -> Unit,
    onUpdateAtmosphereIntensity: (Float) -> Unit,
    onToggleHighContrastBorders: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("studio_category_controls"),
        shape = RoundedCornerShape(16.dp),
        border = borders.subtle
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            when (state.selectedCategory) {
                CustomizationCategory.APPEARANCE -> {
                    AppearanceControls(
                        currentTheme = state.visualTheme,
                        onSelectTheme = onSelectVisualTheme
                    )
                }

                CustomizationCategory.ENVIRONMENT -> {
                    EnvironmentControls(
                        atmosphereIntensity = state.atmosphereIntensity,
                        onUpdateAtmosphere = onUpdateAtmosphereIntensity
                    )
                }

                CustomizationCategory.GLASS -> {
                    GlassControls(
                        glassOpacity = state.glassOpacity,
                        borderIntensity = state.borderIntensity,
                        onUpdateOpacity = onUpdateGlassOpacity,
                        onUpdateBorder = onUpdateBorderIntensity
                    )
                }

                CustomizationCategory.COLOR -> {
                    ColorControls(
                        currentAccent = state.accent,
                        onSelectAccent = onSelectAccent
                    )
                }

                CustomizationCategory.TYPOGRAPHY -> {
                    TypographyControls()
                }

                CustomizationCategory.LAYOUT -> {
                    LayoutControls(
                        currentDensity = state.layoutDensity,
                        onSelectDensity = onSelectLayoutDensity
                    )
                }

                CustomizationCategory.NAVIGATION -> {
                    NavigationControls(
                        currentEntryPoint = state.primaryEntryPoint,
                        onSelectEntryPoint = onSelectPrimaryEntryPoint
                    )
                }

                CustomizationCategory.MOTION -> {
                    MotionControls(
                        currentMotion = state.motionLevel,
                        onSelectMotion = onSelectMotionLevel
                    )
                }

                CustomizationCategory.ACCESSIBILITY -> {
                    AccessibilityControls(
                        highContrastBorders = state.highContrastBorders,
                        onToggleHighContrast = onToggleHighContrastBorders
                    )
                }

                CustomizationCategory.HORROR -> {
                    HorrorControls(
                        currentLevel = state.horrorLevel,
                        onSelectLevel = onSelectHorrorLevel
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceControls(
    currentTheme: VisualTheme,
    onSelectTheme: (VisualTheme) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Visual Themes",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Select your canonical environmental theme foundation.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemeCard(
                title = "Night Forest",
                subtitle = "Deep nocturnal obsidian & pine mist",
                isSelected = currentTheme == VisualTheme.NIGHT_FOREST,
                onClick = { onSelectTheme(VisualTheme.NIGHT_FOREST) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_card_night_forest")
            )
            ThemeCard(
                title = "Sky",
                subtitle = "Airy alabaster daylight & clouds",
                isSelected = currentTheme == VisualTheme.SKY,
                onClick = { onSelectTheme(VisualTheme.SKY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("theme_card_sky")
            )
        }
    }
}

@Composable
private fun ThemeCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borderColor = if (isSelected) colors.accentBright else colors.borderSubtle
    val bgColor = if (isSelected) colors.accent.copy(alpha = 0.15f) else colors.surface

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column {
            Text(text = title, color = colors.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = subtitle, color = colors.mutedText, fontSize = 10.5.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun EnvironmentControls(
    atmosphereIntensity: Float,
    onUpdateAtmosphere: (Float) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Atmospheric Depth",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Controls the density of nocturnal mist, celestial skylight, and background parallax.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Atmosphere", color = colors.secondaryText, fontSize = 12.sp)
            Text(text = "${"%.1f".format(atmosphereIntensity)}x", color = colors.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = atmosphereIntensity,
            onValueChange = onUpdateAtmosphere,
            valueRange = 0.5f..1.5f,
            steps = 4,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentBright,
                activeTrackColor = colors.accent
            ),
            modifier = Modifier.testTag("slider_atmosphere")
        )
    }
}

@Composable
private fun GlassControls(
    glassOpacity: Float,
    borderIntensity: Float,
    onUpdateOpacity: (Float) -> Unit,
    onUpdateBorder: (Float) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Environmental Glass",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Fine-tune surface opacity and specular border edge definition.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Surface Opacity", color = colors.secondaryText, fontSize = 12.sp)
            Text(text = "${"%.1f".format(glassOpacity)}x", color = colors.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = glassOpacity,
            onValueChange = onUpdateOpacity,
            valueRange = 0.5f..1.5f,
            steps = 4,
            modifier = Modifier.testTag("slider_glass_opacity")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "Border Definition", color = colors.secondaryText, fontSize = 12.sp)
            Text(text = "${"%.1f".format(borderIntensity)}x", color = colors.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = borderIntensity,
            onValueChange = onUpdateBorder,
            valueRange = 0.4f..1.6f,
            steps = 5,
            modifier = Modifier.testTag("slider_border_intensity")
        )
    }
}

@Composable
private fun ColorControls(
    currentAccent: VoidAccent,
    onSelectAccent: (VoidAccent) -> Unit
) {
    val colors = LocalVoidColors.current
    val accents = listOf(
        VoidAccent.Default,
        VoidAccent.Blue,
        VoidAccent.Red,
        VoidAccent.Pine,
        VoidAccent.Amethyst,
        VoidAccent.Solar
    )

    Column {
        Text(
            text = "Accent Color Attunement",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Attune the interactive highlights, focus rings, and primary action buttons.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            accents.forEach { accentOption ->
                val isSelected = currentAccent == accentOption
                Button(
                    onClick = { onSelectAccent(accentOption) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) colors.accent else colors.surface,
                        contentColor = colors.primaryText
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("studio_accent_${accentOption.id}")
                ) {
                    Text(text = accentOption.label.take(4), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun TypographyControls() {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Typography & Hierarchy",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "VOID adheres to system-wide Android font scaling for full accessibility. Headline, Title, Body, and Caption tokens dynamically adapt without clipping.",
            color = colors.secondaryText,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun LayoutControls(
    currentDensity: LayoutDensity,
    onSelectDensity: (LayoutDensity) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Layout Density",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Adjust padding, item gaps, and screen density while keeping 48dp touch targets.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LayoutDensity.entries.forEach { density ->
                val isSelected = currentDensity == density
                Button(
                    onClick = { onSelectDensity(density) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) colors.accent else colors.surface,
                        contentColor = colors.primaryText
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("density_button_${density.name.lowercase()}")
                ) {
                    Text(text = density.displayName, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun NavigationControls(
    currentEntryPoint: PrimaryEntryPoint,
    onSelectEntryPoint: (PrimaryEntryPoint) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Primary Entry Point",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Choose which screen opens when launching VOID.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrimaryEntryPoint.entries.forEach { entryPoint ->
                val isSelected = currentEntryPoint == entryPoint
                Button(
                    onClick = { onSelectEntryPoint(entryPoint) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) colors.accent else colors.surface,
                        contentColor = colors.primaryText
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("entry_point_${entryPoint.name.lowercase()}")
                ) {
                    Text(text = entryPoint.displayName, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun MotionControls(
    currentMotion: MotionLevel,
    onSelectMotion: (MotionLevel) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Motion Physics",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Controls environmental particle drift, transitions, and 3D character levitation.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MotionLevel.entries.forEach { level ->
                val isSelected = currentMotion == level
                Button(
                    onClick = { onSelectMotion(level) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) colors.accent else colors.surface,
                        contentColor = colors.primaryText
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("studio_motion_${level.name.lowercase()}")
                ) {
                    Text(text = level.name.take(4), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun AccessibilityControls(
    highContrastBorders: Boolean,
    onToggleHighContrast: (Boolean) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Accessibility & Contrast",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Enforce strong visual edge contrast across all environmental surfaces.",
            color = colors.secondaryText,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "High Contrast Borders", color = colors.primaryText, fontSize = 13.sp)
            Switch(
                checked = highContrastBorders,
                onCheckedChange = onToggleHighContrast,
                modifier = Modifier.testTag("switch_high_contrast")
            )
        }
    }
}

@Composable
private fun HorrorControls(
    currentLevel: HorrorLevel,
    onSelectLevel: (HorrorLevel) -> Unit
) {
    val colors = LocalVoidColors.current
    Column {
        Text(
            text = "Horror & Reality-Layer (Independent)",
            color = colors.primaryText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Reality-layer anomalies are completely decoupled from visual themes (e.g. Night Forest or Sky can both be paired with Horror 0 through 5).",
            color = colors.secondaryText,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HorrorLevel.entries.forEach { level ->
                val isSelected = currentLevel == level
                Button(
                    onClick = { onSelectLevel(level) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) colors.accent else colors.surface,
                        contentColor = colors.primaryText
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("studio_horror_${level.value}")
                ) {
                    Text(text = "${level.value}", fontSize = 12.sp)
                }
            }
        }
    }
}
