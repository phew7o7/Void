package com.example.feature.customization.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.VoidAccent
import com.example.data.settings.PrimaryEntryPoint
import com.example.feature.customization.model.CustomizationCategory
import com.example.feature.customization.model.CustomizationStudioState
import com.example.feature.customization.model.PersonaPreset
import com.example.feature.customization.model.VoidCustomTheme
import com.example.feature.customization.snapshot.CustomizationSnapshot
import com.example.feature.customization.ui.components.ThemePresetCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationStudioScreen(
    state: CustomizationStudioState,
    onNavigateBack: () -> Unit,
    onSelectCategory: (CustomizationCategory) -> Unit,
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
    onApplyChanges: () -> Unit,
    onRevertChanges: () -> Unit,
    onShowResetCategory: (Boolean) -> Unit,
    onShowResetAll: (Boolean) -> Unit,
    onConfirmResetCategory: () -> Unit,
    onConfirmResetAll: () -> Unit,
    onCreateNewTheme: () -> Unit = {},
    onEditTheme: (String) -> Unit = {},
    onDuplicateTheme: (String) -> Unit = {},
    onDeleteTheme: (VoidCustomTheme) -> Unit = {},
    onActivateTheme: (String) -> Unit = {},
    onResetToDefaultTheme: () -> Unit = {},
    onDismissDeleteTheme: () -> Unit = {},
    onConfirmDeleteTheme: () -> Unit = {},
    onSelectPersonaPreset: (PersonaPreset) -> Unit = {},
    onPromptSaveSnapshot: (Boolean) -> Unit = {},
    onSaveSnapshot: (String, String) -> Unit = { _, _ -> },
    onPromptRestoreSnapshot: (CustomizationSnapshot) -> Unit = {},
    onDismissRestoreSnapshot: () -> Unit = {},
    onConfirmRestoreSnapshot: () -> Unit = {},
    onDeleteSnapshot: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Customization Studio",
                            color = colors.primaryText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.hasUnsavedChanges) {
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
                        modifier = Modifier.testTag("studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = colors.primaryText
                        )
                    }
                },
                actions = {
                    if (state.hasUnsavedChanges) {
                        IconButton(
                            onClick = onRevertChanges,
                            modifier = Modifier.testTag("studio_revert_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Revert draft changes",
                                tint = colors.mutedText
                            )
                        }

                        Button(
                            onClick = onApplyChanges,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .padding(end = 8.dp)
                                .testTag("studio_apply_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Apply", fontSize = 12.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent,
        modifier = modifier
            .fillMaxSize()
            .testTag("customization_studio_screen")
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 1. Live Interactive Preview Area
            StudioLivePreview(state = state)

            Spacer(modifier = Modifier.height(16.dp))

            // 2. My Themes & Custom Presets Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MY THEMES & PRESETS",
                    color = colors.mutedText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Button(
                    onClick = onCreateNewTheme,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("btn_create_new_theme")
                ) {
                    Text(text = "+ Create Theme", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // List of saved theme preset cards
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                state.savedThemes.forEach { theme ->
                    ThemePresetCard(
                        theme = theme,
                        isActive = (theme.id == state.activeThemeId),
                        onApply = { onActivateTheme(theme.id) },
                        onEdit = { onEditTheme(theme.id) },
                        onDuplicate = { onDuplicateTheme(theme.id) },
                        onDelete = { onDeleteTheme(theme) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Built-In Persona Presets
            Text(
                text = "PERSONA PRESETS",
                color = colors.mutedText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PersonaPreset.entries.forEach { preset ->
                    val isSelected = state.activePersonaPreset == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPersonaPreset(preset) },
                        label = {
                            Text(
                                text = preset.title,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.primaryText,
                            containerColor = colors.surface,
                            labelColor = colors.secondaryText
                        ),
                        modifier = Modifier.testTag("preset_chip_${preset.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. Customization Snapshots Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CUSTOMIZATION SNAPSHOTS",
                    color = colors.mutedText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                OutlinedButton(
                    onClick = { onPromptSaveSnapshot(true) },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("btn_save_snapshot")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = colors.primaryText
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Save Snapshot", fontSize = 10.5.sp, color = colors.primaryText)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.snapshots.isEmpty()) {
                GlassSurface(
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No saved snapshots. Capture your current visual identity setup to restore it anytime.",
                        color = colors.mutedText,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    state.snapshots.forEach { snapshot ->
                        GlassSurface(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("snapshot_card_${snapshot.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = snapshot.name,
                                        color = colors.primaryText,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Env: ${snapshot.visualTheme.name} • Density: ${snapshot.layoutDensity.displayName}",
                                        color = colors.mutedText,
                                        fontSize = 10.sp
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { onPromptRestoreSnapshot(snapshot) },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("btn_restore_snapshot_${snapshot.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = "Restore snapshot",
                                            tint = colors.accentBright,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onDeleteSnapshot(snapshot.id) },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("btn_delete_snapshot_${snapshot.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete snapshot",
                                            tint = colors.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Category Selector Rail
            Text(
                text = "FINE-TUNE CATEGORIES",
                color = colors.mutedText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomizationCategory.entries.forEach { category ->
                    val isSelected = state.selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(category) },
                        label = {
                            Text(
                                text = "${category.iconGlyph} ${category.displayName}",
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.primaryText,
                            containerColor = colors.surface,
                            labelColor = colors.secondaryText
                        ),
                        modifier = Modifier.testTag("category_chip_${category.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Category Controls Viewport
            StudioCategoryControls(
                state = state,
                onSelectVisualTheme = onSelectVisualTheme,
                onSelectAccent = onSelectAccent,
                onSelectMotionLevel = onSelectMotionLevel,
                onSelectLayoutDensity = onSelectLayoutDensity,
                onSelectPrimaryEntryPoint = onSelectPrimaryEntryPoint,
                onSelectHorrorLevel = onSelectHorrorLevel,
                onUpdateGlassOpacity = onUpdateGlassOpacity,
                onUpdateBorderIntensity = onUpdateBorderIntensity,
                onUpdateAtmosphereIntensity = onUpdateAtmosphereIntensity,
                onToggleHighContrastBorders = onToggleHighContrastBorders
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Reset Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onShowResetCategory(true) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_reset_category")
                ) {
                    Text("Reset ${state.selectedCategory.displayName}", fontSize = 11.5.sp, color = colors.primaryText)
                }

                OutlinedButton(
                    onClick = { onShowResetAll(true) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_reset_all")
                ) {
                    Text("Reset All", fontSize = 11.5.sp, color = colors.error)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Reset to VOID Default (Night Forest)
            OutlinedButton(
                onClick = onResetToDefaultTheme,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_reset_to_default_theme")
            ) {
                Text("Reset Active Theme to VOID Default", fontSize = 11.5.sp, color = colors.secondaryText)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Confirmation Dialog: Delete Custom Theme
        if (state.showDeleteThemeDialog && state.themeToDelete != null) {
            AlertDialog(
                onDismissRequest = onDismissDeleteTheme,
                title = { Text("Delete '${state.themeToDelete.name}'?") },
                text = {
                    Text("Are you sure you want to delete this custom theme? If this theme is currently active, VOID will automatically and safely fall back to Night Forest.")
                },
                confirmButton = {
                    TextButton(onClick = onConfirmDeleteTheme) {
                        Text("Delete", color = colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDeleteTheme) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Dialog: Save Customization Snapshot
        if (state.showSaveSnapshotDialog) {
            var snapshotNameInput by remember { mutableStateOf("") }
            var snapshotDescInput by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { onPromptSaveSnapshot(false) },
                title = { Text("Save Customization Snapshot") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Save your current visual setup (theme, accent, glass, density, motion, and entry point) to easily restore it later.",
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                        OutlinedTextField(
                            value = snapshotNameInput,
                            onValueChange = { snapshotNameInput = it },
                            label = { Text("Snapshot Name") },
                            placeholder = { Text("e.g. Midnight Cyber") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_snapshot_name")
                        )
                        OutlinedTextField(
                            value = snapshotDescInput,
                            onValueChange = { snapshotDescInput = it },
                            label = { Text("Notes (Optional)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_snapshot_description")
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val name = if (snapshotNameInput.isNotBlank()) snapshotNameInput.trim() else "Snapshot ${state.snapshots.size + 1}"
                            onSaveSnapshot(name, snapshotDescInput.trim())
                        },
                        modifier = Modifier.testTag("btn_confirm_save_snapshot")
                    ) {
                        Text("Save", color = colors.accentBright)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onPromptSaveSnapshot(false) }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Dialog: Restore Customization Snapshot
        if (state.showRestoreSnapshotDialog && state.snapshotToRestore != null) {
            AlertDialog(
                onDismissRequest = onDismissRestoreSnapshot,
                title = { Text("Restore Snapshot '${state.snapshotToRestore.name}'?") },
                text = {
                    Text(
                        text = "This will restore your visual theme (${state.snapshotToRestore.visualTheme.name}), glass opacity (${"%.1f".format(state.snapshotToRestore.glassOpacity)}x), layout density (${state.snapshotToRestore.layoutDensity.displayName}), and navigation preferences from this snapshot.",
                        fontSize = 12.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = onConfirmRestoreSnapshot,
                        modifier = Modifier.testTag("btn_confirm_restore_snapshot")
                    ) {
                        Text("Restore", color = colors.accentBright)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissRestoreSnapshot) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Confirmation Dialog: Reset Category
        if (state.showResetCategoryDialog) {
            AlertDialog(
                onDismissRequest = { onShowResetCategory(false) },
                title = { Text("Reset ${state.selectedCategory.displayName}?") },
                text = { Text("This will reset ${state.selectedCategory.displayName} settings to their default values.") },
                confirmButton = {
                    TextButton(onClick = onConfirmResetCategory) {
                        Text("Reset", color = colors.accentBright)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onShowResetCategory(false) }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Confirmation Dialog: Reset All Customization
        if (state.showResetAllDialog) {
            AlertDialog(
                onDismissRequest = { onShowResetAll(false) },
                title = { Text("Reset All Customization?") },
                text = { Text("This will reset all theme, glass, motion, accent, and layout preferences back to factory defaults. Your posts, account, and discovered lore will remain untouched.") },
                confirmButton = {
                    TextButton(onClick = onConfirmResetAll) {
                        Text("Reset All", color = colors.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onShowResetAll(false) }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
