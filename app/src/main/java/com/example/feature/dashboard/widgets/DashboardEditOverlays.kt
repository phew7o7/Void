package com.example.feature.dashboard.widgets

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetDefinition
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetRegistry
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType

/**
 * Wraps any Dashboard widget with spacious, small-screen-safe >=48.dp editing controls.
 * Separates the title/status header from the action bar so controls never crush text on narrow phones.
 */
@Composable
fun DashboardEditableWidgetWrapper(
    instance: DashboardWidgetInstance,
    isFirst: Boolean,
    isLast: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisibility: () -> Unit,
    onConfigure: () -> Unit,
    onRemove: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val motion = LocalVoidMotion.current
    val definition = DashboardWidgetRegistry.definitionFor(instance.type)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motion.finiteSpatialSpec())
            .clip(shapes.card)
            .background(colors.surface.copy(alpha = 0.4f))
            .border(
                if (instance.isVisible) borders.accent else borders.hairline,
                shapes.card
            )
            .padding(10.dp)
            .testTag("editable_widget_${instance.instanceId}")
    ) {
        // Title & status row (unconstrained width on compact phones)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = definition.title,
                    style = typography.titleSmall,
                    color = colors.primaryText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${definition.categoryLabel} • ${instance.size.displayName} • ${if (instance.isVisible) "Visible" else "Hidden"}",
                    style = typography.labelSmall,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Dedicated action bar with 48dp minimum touch targets
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onMoveUp,
                enabled = !isFirst,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("widget_move_up_${instance.instanceId}")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Move ${definition.title} up",
                    tint = if (isFirst) colors.mutedText.copy(alpha = 0.35f) else colors.primaryText
                )
            }

            IconButton(
                onClick = onMoveDown,
                enabled = !isLast,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("widget_move_down_${instance.instanceId}")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Move ${definition.title} down",
                    tint = if (isLast) colors.mutedText.copy(alpha = 0.35f) else colors.primaryText
                )
            }

            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("widget_toggle_visibility_${instance.instanceId}")
            ) {
                Icon(
                    imageVector = if (instance.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (instance.isVisible) "Hide ${definition.title}" else "Show ${definition.title}",
                    tint = if (instance.isVisible) colors.primaryText else colors.mutedText
                )
            }

            IconButton(
                onClick = onConfigure,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("widget_configure_${instance.instanceId}")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Configure ${definition.title}",
                    tint = colors.accentBright
                )
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("widget_remove_${instance.instanceId}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remove ${definition.title}",
                    tint = colors.secondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (instance.isVisible) 1f else 0.42f)
        ) {
            content()
        }
    }
}

@Composable
fun AddWidgetDialog(
    availableWidgets: List<DashboardWidgetDefinition>,
    placedWidgets: List<DashboardWidgetDefinition> = emptyList(),
    onAddWidget: (DashboardWidgetType) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .padding(spacing.md)
                .fillMaxWidth()
                .testTag("add_widget_dialog"),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .heightIn(max = 620.dp),
                shape = shapes.dialog,
                border = borders.standard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ADD WIDGET",
                                style = typography.labelSmall,
                                color = colors.mutedText,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dashboard Modules",
                                style = typography.titleLarge,
                                color = colors.primaryText
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close add widget dialog",
                                tint = colors.secondaryText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        if (availableWidgets.isEmpty()) {
                            Text(
                                text = "All supported widgets are already active on your Dashboard.",
                                style = typography.bodyMedium,
                                color = colors.secondaryText,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            availableWidgets.forEach { def ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sizeIn(minHeight = 56.dp)
                                        .clip(shapes.cornerMedium)
                                        .background(colors.elevatedSurface.copy(alpha = 0.55f))
                                        .border(borders.hairline, shapes.cornerMedium)
                                        .clickable(role = Role.Button, onClick = { onAddWidget(def.type) })
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("add_widget_option_${def.type.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = def.icon,
                                        contentDescription = null,
                                        tint = colors.accentBright,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = def.categoryLabel.uppercase(),
                                            style = typography.labelSmall,
                                            color = colors.mutedText
                                        )
                                        Text(
                                            text = def.title,
                                            style = typography.titleSmall,
                                            color = colors.primaryText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = def.description,
                                            style = typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add ${def.title}",
                                        tint = colors.accentBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (placedWidgets.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ALREADY ON DASHBOARD",
                                style = typography.labelSmall,
                                color = colors.mutedText,
                                fontWeight = FontWeight.Bold
                            )
                            placedWidgets.forEach { def ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(shapes.cornerMedium)
                                        .background(colors.surface.copy(alpha = 0.35f))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = def.icon,
                                        contentDescription = null,
                                        tint = colors.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = def.title,
                                        style = typography.bodySmall,
                                        color = colors.secondaryText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Already added",
                                        tint = colors.mutedText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetConfigDialog(
    instance: DashboardWidgetInstance,
    onApply: (DashboardWidgetSize, DashboardWidgetConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val definition = DashboardWidgetRegistry.definitionFor(instance.type)

    // Buffered state so Cancel discards dialog edits cleanly
    var selectedSize by remember(instance.instanceId) { mutableStateOf(instance.size) }
    var itemLimit by remember(instance.instanceId) { mutableIntStateOf(instance.config.itemLimit) }
    var showSecondary by remember(instance.instanceId) { mutableStateOf(instance.config.showSecondaryMetadata) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .padding(spacing.md)
                .fillMaxWidth()
                .testTag("widget_config_dialog"),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                shape = shapes.dialog,
                border = borders.standard
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "CONFIGURE ${definition.title.uppercase()}",
                        style = typography.labelMedium,
                        color = colors.mutedText,
                        fontWeight = FontWeight.Bold
                    )

                    if (definition.supportedSizes.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Widget Size",
                                style = typography.titleSmall,
                                color = colors.primaryText
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                definition.supportedSizes.forEach { sizeOption ->
                                    val selected = selectedSize == sizeOption
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedSize = sizeOption },
                                        label = { Text(sizeOption.displayName, style = typography.labelLarge) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.accentContainer,
                                            selectedLabelColor = colors.primaryText,
                                            labelColor = colors.secondaryText
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = colors.borderSubtle,
                                            selectedBorderColor = colors.accentBright
                                        ),
                                        shape = shapes.cornerSmall,
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("widget_size_${sizeOption.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (definition.supportsItemLimit) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Items shown: $itemLimit",
                                style = typography.titleSmall,
                                color = colors.primaryText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { itemLimit = (itemLimit - 1).coerceAtLeast(definition.minItemLimit) },
                                    enabled = itemLimit > definition.minItemLimit,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .semantics { contentDescription = "Decrease items shown" }
                                ) {
                                    Text("-")
                                }
                                OutlinedButton(
                                    onClick = { itemLimit = (itemLimit + 1).coerceAtMost(definition.maxItemLimit) },
                                    enabled = itemLimit < definition.maxItemLimit,
                                    modifier = Modifier
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .semantics { contentDescription = "Increase items shown" }
                                ) {
                                    Text("+")
                                }
                            }
                        }
                    }

                    if (definition.supportsMetadataToggle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Show secondary details",
                                style = typography.bodyMedium,
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = showSecondary,
                                onCheckedChange = { showSecondary = it },
                                modifier = Modifier.semantics {
                                    contentDescription = "Toggle secondary details"
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp),
                            shape = shapes.button
                        ) {
                            Text("Cancel", color = colors.primaryText)
                        }
                        Button(
                            onClick = {
                                onApply(
                                    selectedSize,
                                    instance.config.copy(
                                        itemLimit = itemLimit,
                                        showSecondaryMetadata = showSecondary
                                    )
                                )
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("widget_config_apply"),
                            shape = shapes.button,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentBright,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RestoreDefaultLayoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current

    Dialog(onDismissRequest = onDismiss) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .testTag("restore_default_dialog"),
            shape = shapes.dialog,
            border = borders.standard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Restore Default Dashboard?",
                    style = typography.titleMedium,
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "This resets your Dashboard widgets, order, sizes, and visibility back to the standard VOID layout.",
                    style = typography.bodySmall,
                    color = colors.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp),
                        shape = shapes.button
                    ) {
                        Text("Cancel", color = colors.primaryText)
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = 48.dp)
                            .testTag("confirm_restore_default"),
                        shape = shapes.button,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentBright,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Restore")
                    }
                }
            }
        }
    }
}
