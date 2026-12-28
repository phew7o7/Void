package com.example.feature.customization.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.customization.ThemeCreatorUiState
import com.example.feature.customization.ui.components.ThemeCreatorLivePreview
import com.example.feature.customization.ui.components.VoidColorPicker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCreatorScreen(
    uiState: ThemeCreatorUiState,
    onNavigateBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onUpdateEnvironment: (VisualTheme) -> Unit,
    onSetActiveColorProperty: (String) -> Unit,
    onUpdateBackgroundColor: (String) -> Unit,
    onUpdateSurfaceColor: (String) -> Unit,
    onUpdateElevatedSurfaceColor: (String) -> Unit,
    onUpdatePrimaryTextColor: (String) -> Unit,
    onUpdateSecondaryTextColor: (String) -> Unit,
    onUpdateAccentColor: (String) -> Unit,
    onUpdateBorderColor: (String) -> Unit,
    onUpdateGlassOpacity: (Float) -> Unit,
    onUpdateGlassBlur: (Float) -> Unit,
    onUpdateBorderIntensity: (Float) -> Unit,
    onUpdateAtmosphereIntensity: (Float) -> Unit,
    onUpdateLayoutDensity: (LayoutDensity) -> Unit,
    onUpdateMotionLevel: (MotionLevel) -> Unit,
    onSaveTheme: () -> Unit,
    onSaveAsNew: () -> Unit,
    onApplyTheme: () -> Unit,
    onShowResetDraft: (Boolean) -> Unit,
    onConfirmResetDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val draftTheme = uiState.draftTheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Theme Creator",
                            color = colors.primaryText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.hasUnsavedChanges) {
                            Text(
                                text = "Unsaved draft changes",
                                color = colors.accentBright,
                                fontSize = 10.sp
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("creator_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = colors.primaryText
                        )
                    }
                },
                actions = {
                    // Reset Draft
                    if (uiState.hasUnsavedChanges) {
                        IconButton(
                            onClick = { onShowResetDraft(true) },
                            modifier = Modifier.testTag("creator_reset_draft_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Reset draft to saved state",
                                tint = colors.mutedText
                            )
                        }
                    }

                    // Save
                    Button(
                        onClick = onSaveTheme,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("creator_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Save", fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Apply
                    Button(
                        onClick = onApplyTheme,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .padding(end = 8.dp)
                            .testTag("creator_apply_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.background,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Apply", color = colors.background, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier
            .fillMaxSize()
            .testTag("theme_creator_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 1. Real-time Live Preview Area
            ThemeCreatorLivePreview(theme = draftTheme)

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Theme Identity & Environment Selection
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "THEME IDENTITY",
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = draftTheme.name,
                        onValueChange = onUpdateName,
                        label = { Text("Theme Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentBright,
                            unfocusedBorderColor = colors.borderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_theme_name")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Environmental Backdrop",
                        color = colors.primaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Environmental style operates independently of your custom color palette.",
                        color = colors.secondaryText,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VisualTheme.entries.forEach { env ->
                            val isSelected = draftTheme.environment == env
                            FilterChip(
                                selected = isSelected,
                                onClick = { onUpdateEnvironment(env) },
                                label = { Text(if (env == VisualTheme.NIGHT_FOREST) "◐ Night Forest" else "☁ Sky") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accent,
                                    selectedLabelColor = colors.primaryText
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chip_env_${env.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Color Customization Section
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "COLOR PALETTE ATTUNEMENT",
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Color Target Selector Chips
                    val colorTargets = listOf(
                        "ACCENT" to "Accent",
                        "BACKGROUND" to "Background",
                        "SURFACE" to "Surface",
                        "ELEVATED_SURFACE" to "Elevated",
                        "PRIMARY_TEXT" to "Primary Text",
                        "SECONDARY_TEXT" to "Secondary Text",
                        "BORDER" to "Border"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        colorTargets.forEach { (key, label) ->
                            val isSelected = uiState.activeColorProperty == key
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSetActiveColorProperty(key) },
                                label = { Text(label, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.accent,
                                    selectedLabelColor = colors.primaryText
                                ),
                                modifier = Modifier.testTag("chip_color_$key")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Active Color Picker
                    when (uiState.activeColorProperty) {
                        "ACCENT" -> VoidColorPicker(
                            selectedHex = draftTheme.accentColorHex,
                            onColorChanged = onUpdateAccentColor,
                            label = "Accent Highlight & Action Color"
                        )
                        "BACKGROUND" -> VoidColorPicker(
                            selectedHex = draftTheme.backgroundColorHex,
                            onColorChanged = onUpdateBackgroundColor,
                            label = "Base Background"
                        )
                        "SURFACE" -> VoidColorPicker(
                            selectedHex = draftTheme.surfaceColorHex,
                            onColorChanged = onUpdateSurfaceColor,
                            label = "Primary Card & Surface"
                        )
                        "ELEVATED_SURFACE" -> VoidColorPicker(
                            selectedHex = draftTheme.elevatedSurfaceColorHex,
                            onColorChanged = onUpdateElevatedSurfaceColor,
                            label = "Elevated Surface & Dropdowns"
                        )
                        "PRIMARY_TEXT" -> VoidColorPicker(
                            selectedHex = draftTheme.primaryTextColorHex,
                            onColorChanged = onUpdatePrimaryTextColor,
                            label = "Primary Text & Headlines"
                        )
                        "SECONDARY_TEXT" -> VoidColorPicker(
                            selectedHex = draftTheme.secondaryTextColorHex,
                            onColorChanged = onUpdateSecondaryTextColor,
                            label = "Secondary & Meta Text"
                        )
                        "BORDER" -> VoidColorPicker(
                            selectedHex = draftTheme.borderColorHex,
                            onColorChanged = onUpdateBorderColor,
                            label = "Border & Edge Lines"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Glass & Borders Section
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ENVIRONMENTAL GLASS & BORDERS",
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Glass Opacity", color = colors.secondaryText, fontSize = 12.sp)
                        Text(text = "${(draftTheme.glassOpacity * 100).toInt()}%", color = colors.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = draftTheme.glassOpacity,
                        onValueChange = onUpdateGlassOpacity,
                        valueRange = 0.2f..1.2f,
                        modifier = Modifier.testTag("creator_slider_glass_opacity")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Border Definition", color = colors.secondaryText, fontSize = 12.sp)
                        Text(text = "${"%.1f".format(draftTheme.borderIntensity)}x", color = colors.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = draftTheme.borderIntensity,
                        onValueChange = onUpdateBorderIntensity,
                        valueRange = 0.4f..1.8f,
                        modifier = Modifier.testTag("creator_slider_border_intensity")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Atmosphere, Motion & Density
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "ATMOSPHERE, DENSITY & MOTION",
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Atmosphere
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Atmospheric Depth", color = colors.secondaryText, fontSize = 12.sp)
                        Text(text = "${"%.1f".format(draftTheme.atmosphereIntensity)}x", color = colors.accentBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = draftTheme.atmosphereIntensity,
                        onValueChange = onUpdateAtmosphereIntensity,
                        valueRange = 0.4f..1.8f,
                        modifier = Modifier.testTag("creator_slider_atmosphere")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Layout Density
                    Text(text = "Layout Density", color = colors.primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LayoutDensity.entries.forEach { density ->
                            val isSelected = draftTheme.layoutDensity == density
                            Button(
                                onClick = { onUpdateLayoutDensity(density) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) colors.accent else colors.surface,
                                    contentColor = colors.primaryText
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("creator_density_${density.name.lowercase()}")
                            ) {
                                Text(text = density.displayName, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Motion Level
                    Text(text = "Motion Physics", color = colors.primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MotionLevel.entries.forEach { level ->
                            val isSelected = draftTheme.motionLevel == level
                            Button(
                                onClick = { onUpdateMotionLevel(level) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) colors.accent else colors.surface,
                                    contentColor = colors.primaryText
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .testTag("creator_motion_${level.name.lowercase()}")
                            ) {
                                Text(text = level.name.take(4), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 6. Secondary Bottom Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveAsNew,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_save_as_new")
                ) {
                    Text("Save As New", fontSize = 12.sp, color = colors.primaryText)
                }

                Button(
                    onClick = onApplyTheme,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_bottom_apply")
                ) {
                    Text("Apply Theme", fontSize = 12.sp, color = colors.background, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }

        // Reset Draft Confirmation Dialog
        if (uiState.showResetDraftDialog) {
            AlertDialog(
                onDismissRequest = { onShowResetDraft(false) },
                title = { Text("Reset Draft Changes?") },
                text = { Text("Discard all unsaved edits made during this session and revert to the saved theme state?") },
                confirmButton = {
                    TextButton(onClick = onConfirmResetDraft) {
                        Text("Reset Draft", color = colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onShowResetDraft(false) }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
