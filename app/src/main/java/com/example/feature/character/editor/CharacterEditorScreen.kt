package com.example.feature.character.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.feature.character.engine3d.Character3DRenderer
import com.example.feature.character.model.AccessoryConfig
import com.example.feature.character.model.AccessoryType
import com.example.feature.character.model.AnimationConfig
import com.example.feature.character.model.BodyConfig
import com.example.feature.character.model.CharacterConfiguration
import com.example.feature.character.model.ClothingConfig
import com.example.feature.character.model.EyeShape
import com.example.feature.character.model.FaceConfig
import com.example.feature.character.model.GarmentType
import com.example.feature.character.model.HeadConfig
import com.example.feature.character.model.HeadShape
import com.example.feature.character.model.HornType
import com.example.feature.character.model.LimbConfig
import com.example.feature.character.model.LimbType
import com.example.feature.character.model.MaterialConfig
import com.example.feature.character.model.MouthShape

/**
 * VOID 3D Character Creator Screen ("Blender, but baby mode").
 * Features continuous multi-axis sliders, facial customization, modular limb system,
 * undo/redo, presets, category reset, and unsaved changes protection.
 */
@Composable
fun CharacterEditorScreen(
    uiState: CharacterEditorUiState,
    onNavigateBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onUpdateBody: ((BodyConfig) -> BodyConfig) -> Unit,
    onUpdateHead: ((HeadConfig) -> HeadConfig) -> Unit,
    onUpdateFace: ((FaceConfig) -> FaceConfig) -> Unit,
    onUpdateLimbs: ((LimbConfig) -> LimbConfig) -> Unit,
    onAddLimb: (LimbType) -> Unit,
    onRemoveLimb: (String) -> Unit,
    onUpdateClothing: ((ClothingConfig) -> ClothingConfig) -> Unit,
    onUpdateAccessories: ((AccessoryConfig) -> AccessoryConfig) -> Unit,
    onUpdateMaterial: ((MaterialConfig) -> MaterialConfig) -> Unit,
    onUpdateAnimation: ((AnimationConfig) -> AnimationConfig) -> Unit,
    onLoadPreset: (CharacterConfiguration) -> Unit,
    onResetCurrentCategory: () -> Unit,
    onResetEntireVessel: () -> Unit,
    onRequestExit: (() -> Unit) -> Unit,
    onDismissExitConfirmation: () -> Unit,
    onSaveCharacter: ((() -> Unit)?) -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val isDark = colors.isDark

    val config = uiState.configuration
    val tabTitles = listOf("BODY", "HEAD", "FACE", "LIMBS", "CLOTHING", "ACCESSORY", "MATERIAL", "MOTION")
    var showResetMenu by remember { mutableStateOf(false) }

    // Custom Color Hue state
    var customHue by remember { mutableFloatStateOf(185f) } // default cyan hue

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("character_editor_screen")
    ) {
        // 1. Top Navigation & Action Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onRequestExit(onNavigateBack) },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column {
                    Text(
                        text = "VESSEL FORGE // 3D",
                        color = colors.mutedText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp
                    )
                    Text(
                        text = "Character Creator",
                        color = colors.primaryText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Undo Button
                IconButton(
                    onClick = onUndo,
                    enabled = uiState.canUndo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (uiState.canUndo) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Redo Button
                IconButton(
                    onClick = onRedo,
                    enabled = uiState.canRedo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("editor_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (uiState.canRedo) colors.primaryText else colors.mutedText.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Reset Menu
                Box {
                    IconButton(
                        onClick = { showResetMenu = true },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("editor_reset_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Reset Options",
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showResetMenu,
                        onDismissRequest = { showResetMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Reset Current Category") },
                            onClick = {
                                showResetMenu = false
                                onResetCurrentCategory()
                            },
                            modifier = Modifier.testTag("reset_category_button")
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Entire Vessel") },
                            onClick = {
                                showResetMenu = false
                                onResetEntireVessel()
                            },
                            modifier = Modifier.testTag("reset_entire_vessel_button")
                        )
                    }
                }

                // Attune / Save Button
                Button(
                    onClick = { onSaveCharacter(null) },
                    enabled = !uiState.isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .sizeIn(minHeight = 44.dp)
                        .testTag("editor_save_button")
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = if (isDark) colors.background else Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (uiState.hasUnsavedChanges) "Attune *" else "Attune",
                        color = if (isDark) colors.background else Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Notification Banner
        uiState.userMessage?.let { msg ->
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accent.copy(alpha = 0.15f))
                    .border(BorderStroke(0.6.dp, colors.accentBright.copy(alpha = 0.4f)), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("editor_user_message")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = msg, color = colors.primaryText, fontSize = 12.sp)
                    IconButton(onClick = onClearMessage, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = colors.secondaryText, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 2. Real-Time 3D Viewport Stage
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp),
            shape = RoundedCornerShape(22.dp),
            border = borders.subtle
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Character3DRenderer(
                    config = config,
                    isInteractive = true,
                    showPedestal = true
                )

                Text(
                    text = "Orbit • Zoom • Horizon Guide",
                    color = colors.mutedText,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Preset Quick Starters Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "STARTING TEMPLATES",
                color = colors.mutedText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val presets = listOf(
                "Genesis" to CharacterConfiguration.genesis(),
                "Minimal" to CharacterConfiguration.minimal(),
                "Astral" to CharacterConfiguration.astral(),
                "Experimental" to CharacterConfiguration.experimental()
            )
            items(presets) { (label, preset) ->
                Box(
                    modifier = Modifier
                        .sizeIn(minHeight = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .border(BorderStroke(0.6.dp, colors.borderSubtle.copy(alpha = 0.4f)), RoundedCornerShape(10.dp))
                        .clickable { onLoadPreset(preset) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = label, color = colors.secondaryText, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4. Category Tabs
        ScrollableTabRow(
            selectedTabIndex = uiState.selectedTab,
            containerColor = Color.Transparent,
            contentColor = colors.primaryText,
            edgePadding = 0.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[uiState.selectedTab]),
                    color = colors.accentBright,
                    height = 2.dp
                )
            },
            divider = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(colors.borderSubtle.copy(alpha = 0.35f))
                )
            }
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = uiState.selectedTab == index,
                    onClick = { onSelectTab(index) },
                    modifier = Modifier.sizeIn(minHeight = 44.dp),
                    text = {
                        Text(
                            text = title,
                            color = if (uiState.selectedTab == index) colors.primaryText else colors.mutedText,
                            fontSize = 11.sp,
                            fontWeight = if (uiState.selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 1.1.sp
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 5. Scrollable Parameter Deck ("Blender, baby mode")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            when (uiState.selectedTab) {
                // TAB 0: BODY (Independent Continuous Axes)
                0 -> {
                    ContinuousSliderControl(
                        label = "Height (Y-Scale)",
                        value = config.body.height,
                        range = 0.5f..2.2f,
                        onValueChange = { onUpdateBody { b -> b.copy(height = it) } },
                        testTag = "slider_body_height"
                    )
                    ContinuousSliderControl(
                        label = "Width (X-Scale)",
                        value = config.body.width,
                        range = 0.5f..2.2f,
                        onValueChange = { onUpdateBody { b -> b.copy(width = it) } },
                        testTag = "slider_body_width"
                    )
                    ContinuousSliderControl(
                        label = "Torso Thickness (Z-Depth)",
                        value = config.body.torsoThickness,
                        range = 0.5f..2.2f,
                        onValueChange = { onUpdateBody { b -> b.copy(torsoThickness = it) } },
                        testTag = "slider_body_thickness"
                    )
                    ContinuousSliderControl(
                        label = "Head Scale Proportion",
                        value = config.body.headScale,
                        range = 0.5f..2.2f,
                        onValueChange = { onUpdateBody { b -> b.copy(headScale = it) } },
                        testTag = "slider_head_scale"
                    )
                }

                // TAB 1: HEAD
                1 -> {
                    ControlHeader("HEAD GEOMETRIC BASE")
                    ChipSelector(
                        options = HeadShape.entries.map { it.name },
                        selected = config.head.headShape.name,
                        onSelect = { onUpdateHead { h -> h.copy(headShape = HeadShape.valueOf(it)) } },
                        testTag = "chip_head_shape"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ContinuousSliderControl(
                        label = "Head Width",
                        value = config.head.headWidth,
                        range = 0.5f..2.0f,
                        onValueChange = { onUpdateHead { h -> h.copy(headWidth = it) } },
                        testTag = "slider_head_width"
                    )
                    ContinuousSliderControl(
                        label = "Head Height",
                        value = config.head.headHeight,
                        range = 0.5f..2.0f,
                        onValueChange = { onUpdateHead { h -> h.copy(headHeight = it) } },
                        testTag = "slider_head_height"
                    )
                    ContinuousSliderControl(
                        label = "Head Depth",
                        value = config.head.headDepth,
                        range = 0.5f..2.0f,
                        onValueChange = { onUpdateHead { h -> h.copy(headDepth = it) } },
                        testTag = "slider_head_depth"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ControlHeader("SPIRE & CREST")
                    ChipSelector(
                        options = HornType.entries.map { it.name },
                        selected = config.head.hornType.name,
                        onSelect = { onUpdateHead { h -> h.copy(hornType = HornType.valueOf(it)) } },
                        testTag = "chip_horn_type"
                    )
                }

                // TAB 2: FACE (Eyes & Mouth Architecture)
                2 -> {
                    ControlHeader("EYE CRYSTAL SHAPE")
                    ChipSelector(
                        options = EyeShape.entries.map { it.name },
                        selected = config.face.eyeShape.name,
                        onSelect = { onUpdateFace { f -> f.copy(eyeShape = EyeShape.valueOf(it)) } },
                        testTag = "chip_eye_shape"
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ContinuousSliderControl(
                        label = "Eye Scale",
                        value = config.face.eyeScale,
                        range = 0.5f..2.0f,
                        onValueChange = { onUpdateFace { f -> f.copy(eyeScale = it) } },
                        testTag = "slider_eye_scale"
                    )
                    ContinuousSliderControl(
                        label = "Eye Spacing",
                        value = config.face.eyeSpacing,
                        range = 0.5f..2.0f,
                        onValueChange = { onUpdateFace { f -> f.copy(eyeSpacing = it) } },
                        testTag = "slider_eye_spacing"
                    )
                    ContinuousSliderControl(
                        label = "Eye Elevation",
                        value = config.face.eyeHeight,
                        range = -0.2f..0.2f,
                        onValueChange = { onUpdateFace { f -> f.copy(eyeHeight = it) } },
                        testTag = "slider_eye_height"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    ControlHeader("MOUTH / EMISSION SEAM")
                    ChipSelector(
                        options = MouthShape.entries.map { it.name },
                        selected = config.face.mouthShape.name,
                        onSelect = { onUpdateFace { f -> f.copy(mouthShape = MouthShape.valueOf(it)) } },
                        testTag = "chip_mouth_shape"
                    )

                    if (config.face.mouthShape != MouthShape.NONE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ContinuousSliderControl(
                            label = "Mouth Width",
                            value = config.face.mouthSize,
                            range = 0.5f..2.0f,
                            onValueChange = { onUpdateFace { f -> f.copy(mouthSize = it) } },
                            testTag = "slider_mouth_size"
                        )
                        ContinuousSliderControl(
                            label = "Mouth Elevation",
                            value = config.face.mouthHeight,
                            range = -0.25f..0.05f,
                            onValueChange = { onUpdateFace { f -> f.copy(mouthHeight = it) } },
                            testTag = "slider_mouth_height"
                        )
                    }
                }

                // TAB 3: LIMBS (Per-Limb & Multi-Limb System)
                3 -> {
                    ControlHeader("ARM CONFIGURATION (0 TO 6)")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 2, 4, 6).forEach { count ->
                            SelectablePill(
                                label = "$count Arms",
                                isSelected = config.limbs.armCount == count,
                                onClick = { onUpdateLimbs { l -> l.copy(armCount = count) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (config.limbs.armCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ContinuousSliderControl(
                            label = "Arm Length",
                            value = config.limbs.armLength,
                            range = 0.5f..2.0f,
                            onValueChange = { onUpdateLimbs { l -> l.copy(armLength = it) } },
                            testTag = "slider_arm_length"
                        )
                        ContinuousSliderControl(
                            label = "Arm Thickness",
                            value = config.limbs.armThickness,
                            range = 0.5f..2.0f,
                            onValueChange = { onUpdateLimbs { l -> l.copy(armThickness = it) } },
                            testTag = "slider_arm_thickness"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ControlHeader("LEG CONFIGURATION (0 TO 4)")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 2, 4).forEach { count ->
                            SelectablePill(
                                label = "$count Legs",
                                isSelected = config.limbs.legCount == count,
                                onClick = { onUpdateLimbs { l -> l.copy(legCount = count) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (config.limbs.legCount > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ContinuousSliderControl(
                            label = "Leg Length",
                            value = config.limbs.legLength,
                            range = 0.5f..2.0f,
                            onValueChange = { onUpdateLimbs { l -> l.copy(legLength = it) } },
                            testTag = "slider_leg_length"
                        )
                        ContinuousSliderControl(
                            label = "Leg Thickness",
                            value = config.limbs.legThickness,
                            range = 0.5f..2.0f,
                            onValueChange = { onUpdateLimbs { l -> l.copy(legThickness = it) } },
                            testTag = "slider_leg_thickness"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ControlHeader("MODULAR APPENDAGES")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Crystalline Wings", color = colors.primaryText, fontSize = 13.sp)
                        Switch(
                            checked = config.limbs.hasWings,
                            onCheckedChange = { onUpdateLimbs { l -> l.copy(hasWings = it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accentBright)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Resonance Tail", color = colors.primaryText, fontSize = 13.sp)
                        Switch(
                            checked = config.limbs.hasTail,
                            onCheckedChange = { onUpdateLimbs { l -> l.copy(hasTail = it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accentBright)
                        )
                    }

                    // Custom Limbs List
                    if (config.limbs.customLimbs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ControlHeader("ATTACHED CUSTOM PRIMITIVES")
                        config.limbs.customLimbs.forEach { limb ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${limb.type.name} (Len: ${String.format(java.util.Locale.US, "%.1f", limb.length)})", color = colors.secondaryText, fontSize = 12.sp)
                                IconButton(onClick = { onRemoveLimb(limb.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove limb", tint = Color(0xFFFF8A80), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { onAddLimb(LimbType.ARM) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.sizeIn(minHeight = 44.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("+ Add Custom Limb Primitive", color = colors.primaryText, fontSize = 11.5.sp)
                    }
                }

                // TAB 4: CLOTHING
                4 -> {
                    ControlHeader("GARMENT ATTIRE")
                    ChipSelector(
                        options = GarmentType.entries.map { it.name },
                        selected = config.clothing.garmentType.name,
                        onSelect = { onUpdateClothing { c -> c.copy(garmentType = GarmentType.valueOf(it)) } },
                        testTag = "chip_garment_type"
                    )

                    if (config.clothing.garmentType != GarmentType.NONE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ContinuousSliderControl(
                            label = "Garment Volume Scale",
                            value = config.clothing.scale,
                            range = 0.8f..1.5f,
                            onValueChange = { onUpdateClothing { c -> c.copy(scale = it) } },
                            testTag = "slider_clothing_scale"
                        )
                    }
                }

                // TAB 5: ACCESSORIES
                5 -> {
                    ControlHeader("ORBITAL ACCESSORIES")
                    ChipSelector(
                        options = AccessoryType.entries.map { it.name },
                        selected = config.accessories.accessoryType.name,
                        onSelect = { onUpdateAccessories { a -> a.copy(accessoryType = AccessoryType.valueOf(it)) } },
                        testTag = "chip_accessory_type"
                    )

                    if (config.accessories.accessoryType != AccessoryType.NONE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        ContinuousSliderControl(
                            label = "Accessory Scale",
                            value = config.accessories.scale,
                            range = 0.5f..2.0f,
                            onValueChange = { onUpdateAccessories { a -> a.copy(scale = it) } },
                            testTag = "slider_accessory_scale"
                        )
                        ContinuousSliderControl(
                            label = "Orbit Rotation Speed",
                            value = config.accessories.orbitSpeed,
                            range = 0.2f..3.0f,
                            onValueChange = { onUpdateAccessories { a -> a.copy(orbitSpeed = it) } },
                            testTag = "slider_accessory_speed"
                        )
                    }
                }

                // TAB 6: MATERIALS & FREEDOM COLOR PICKER
                6 -> {
                    ControlHeader("CURATED VOID PALETTES")
                    val curatedPalette = listOf(
                        0xFF00E5FF, // VOID Cyan
                        0xFFF5F5F5, // Starlight
                        0xFFD500F9, // Astral Violet
                        0xFFFFAB00, // Solar Gold
                        0xFF00E676, // Emerald Void
                        0xFFFF1744, // Rift Crimson
                        0xFF607D8B, // Abyssal Slate
                        0xFFB0BEC5  // Lunar Silver
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        items(curatedPalette) { colorVal ->
                            val isSelected = config.material.baseColor == colorVal
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorVal))
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 3.dp else 1.dp,
                                            if (isSelected) Color.White else Color.White.copy(alpha = 0.3f)
                                        ),
                                        CircleShape
                                    )
                                    .clickable { onUpdateMaterial { m -> m.copy(baseColor = colorVal) } }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    ControlHeader("CONTINUOUS HUE SPECTRUM (360° FREEDOM)")
                    Slider(
                        value = customHue,
                        onValueChange = { hue ->
                            customHue = hue
                            val hsv = floatArrayOf(hue, 0.9f, 0.95f)
                            val argb = android.graphics.Color.HSVToColor(hsv).toLong() and 0xFFFFFFFF
                            onUpdateMaterial { m -> m.copy(baseColor = argb) }
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = colors.accentBright
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("slider_custom_hue")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    ContinuousSliderControl(
                        label = "Metallic Luster",
                        value = config.material.metallic,
                        range = 0.0f..1.0f,
                        onValueChange = { onUpdateMaterial { m -> m.copy(metallic = it) } },
                        testTag = "slider_metallic"
                    )

                    ContinuousSliderControl(
                        label = "Roughness / Matte",
                        value = config.material.roughness,
                        range = 0.0f..1.0f,
                        onValueChange = { onUpdateMaterial { m -> m.copy(roughness = it) } },
                        testTag = "slider_roughness"
                    )

                    ContinuousSliderControl(
                        label = "Glow Intensity",
                        value = config.material.glowIntensity,
                        range = 0.0f..1.0f,
                        onValueChange = { onUpdateMaterial { m -> m.copy(glowIntensity = it) } },
                        testTag = "slider_glow"
                    )
                }

                // TAB 7: MOTION & IDLE DYNAMICS
                7 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Idle Spatial Levitation", color = colors.primaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("Subtle breathing floating oscillation", color = colors.secondaryText, fontSize = 11.5.sp)
                        }

                        Switch(
                            checked = config.animation.isEnabled,
                            onCheckedChange = { onUpdateAnimation { a -> a.copy(isEnabled = it) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.accentBright)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    ContinuousSliderControl(
                        label = "Animation Speed",
                        value = config.animation.speed,
                        range = 0.5f..2.0f,
                        onValueChange = { onUpdateAnimation { a -> a.copy(speed = it) } },
                        testTag = "slider_anim_speed"
                    )

                    ContinuousSliderControl(
                        label = "Animation Amplitude",
                        value = config.animation.amplitude,
                        range = 0.0f..1.0f,
                        onValueChange = { onUpdateAnimation { a -> a.copy(amplitude = it) } },
                        testTag = "slider_anim_amplitude"
                    )
                }
            }
        }

        // Unsaved Changes Confirmation Dialog
        if (uiState.showExitConfirmation) {
            AlertDialog(
                onDismissRequest = onDismissExitConfirmation,
                title = { Text("Unsaved Vessel Adjustments") },
                text = { Text("You have modified your vessel parameters. Would you like to attune and save your changes before leaving, or discard adjustments?") },
                confirmButton = {
                    Button(
                        onClick = {
                            onSaveCharacter { onNavigateBack() }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentBright)
                    ) {
                        Text("Attune & Exit")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onNavigateBack) {
                        Text("Discard & Exit", color = Color(0xFFFF8A80))
                    }
                }
            )
        }
    }
}

@Composable
private fun ContinuousSliderControl(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    val colors = LocalVoidColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = colors.primaryText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = String.format(java.util.Locale.US, "%.2f", value),
                color = colors.mutedText,
                fontSize = 11.5.sp
            )
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.accentBright,
                activeTrackColor = colors.accentBright,
                inactiveTrackColor = colors.borderSubtle.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
        )
    }
}

@Composable
private fun ControlHeader(title: String) {
    val colors = LocalVoidColors.current
    Text(
        text = title,
        color = colors.mutedText,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
    )
}

@Composable
private fun ChipSelector(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    testTag: String
) {
    val colors = LocalVoidColors.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        items(options) { opt ->
            val isSelected = opt == selected
            Box(
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
                    .border(
                        BorderStroke(
                            1.dp,
                            if (isSelected) colors.accentBright else colors.borderSubtle.copy(alpha = 0.4f)
                        ),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = opt.replace("_", " "),
                    color = if (isSelected) colors.primaryText else colors.secondaryText,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    Box(
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.04f))
            .border(
                BorderStroke(
                    1.dp,
                    if (isSelected) colors.accentBright else colors.borderSubtle.copy(alpha = 0.4f)
                ),
                RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(radius = 24.dp),
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) colors.primaryText else colors.secondaryText,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
