package com.example.core.ui.module

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.ui.glass.GlassSurface
import com.example.core.ui.theme.LocalVoidBorders
import com.example.core.ui.theme.LocalVoidColors
import com.example.core.ui.theme.LocalVoidShapes
import com.example.core.ui.theme.LocalVoidSpacing
import com.example.core.ui.theme.LocalVoidTypography

/**
 * Reusable VOID Module Detail presentation.
 *
 * Displays:
 * - Module identity, category, and availability state
 * - Description, overview, and capabilities
 * - Explicit explanation when unavailable, in development, or requiring setup
 * - Sticky bottom action bar so primary controls are always immediately reachable
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModuleDetailDialog(
    module: VoidModule,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onOpenModule: ((VoidModule) -> Unit)? = null,
    onSetupModule: ((VoidModule) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalVoidColors.current
    val borders = LocalVoidBorders.current
    val spacing = LocalVoidSpacing.current
    val shapes = LocalVoidShapes.current
    val typography = LocalVoidTypography.current
    val onAccentColor = MaterialTheme.colorScheme.onPrimary

    val statusTitle = when (module.state) {
        ModuleState.AVAILABLE -> "ACTIVE SECTOR"
        ModuleState.COMING_SOON -> "SECTOR IN DEVELOPMENT"
        ModuleState.UNAVAILABLE -> "CURRENTLY UNAVAILABLE"
        ModuleState.REQUIRES_SETUP -> "SETUP REQUIRED"
        ModuleState.DISABLED -> "SECTOR DISABLED"
    }

    val statusColor = when (module.state) {
        ModuleState.AVAILABLE -> colors.accentBright
        ModuleState.REQUIRES_SETUP -> colors.warning
        else -> colors.mutedText
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .padding(spacing.md)
                .fillMaxWidth()
                .testTag("module_detail_dialog"),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .heightIn(max = 640.dp),
                shape = shapes.dialog,
                border = borders.standard
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header bar (sticky)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = spacing.lg, end = spacing.sm, top = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(shapes.cornerSmall)
                                .background(colors.elevatedSurface.copy(alpha = 0.7f))
                                .border(borders.hairline, shapes.cornerSmall)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = module.category.displayName.uppercase(),
                                style = typography.labelSmall,
                                color = colors.secondaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("module_detail_close_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close module details",
                                tint = colors.secondaryText
                            )
                        }
                    }

                    // Scrollable body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = spacing.lg, vertical = spacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Sector Icon Orb
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    if (module.state == ModuleState.AVAILABLE) {
                                        colors.accentContainer
                                    } else {
                                        colors.elevatedSurface.copy(alpha = 0.65f)
                                    }
                                )
                                .border(
                                    if (module.state == ModuleState.AVAILABLE) borders.accent else borders.subtle,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = module.icon,
                                contentDescription = module.displayName,
                                tint = if (module.state == ModuleState.AVAILABLE) colors.primaryText else colors.secondaryText,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = module.displayName,
                            style = typography.headlineSmall,
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = statusTitle,
                            style = typography.labelMedium,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("module_detail_status")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = module.description,
                            style = typography.bodyMedium,
                            color = colors.secondaryText,
                            textAlign = TextAlign.Center
                        )

                        if (module.interestTags.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                module.interestTags.forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(shapes.cornerSmall)
                                            .background(colors.elevatedSurface.copy(alpha = 0.55f))
                                            .border(borders.hairline, shapes.cornerSmall)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = typography.labelSmall,
                                            color = colors.mutedText
                                        )
                                    }
                                }
                            }
                        }

                        if (!module.previewSummary.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.cornerMedium)
                                    .background(colors.elevatedSurface.copy(alpha = 0.55f))
                                    .border(borders.hairline, shapes.cornerMedium)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "OVERVIEW",
                                    style = typography.labelSmall,
                                    color = colors.mutedText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = module.previewSummary,
                                    style = typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                        }

                        if (module.capabilities.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.cornerMedium)
                                    .background(colors.elevatedSurface.copy(alpha = 0.45f))
                                    .border(borders.hairline, shapes.cornerMedium)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (module.state == ModuleState.AVAILABLE) "CAPABILITIES" else "PLANNED CAPABILITIES",
                                    style = typography.labelSmall,
                                    color = colors.mutedText,
                                    fontWeight = FontWeight.Bold
                                )
                                module.capabilities.forEach { capability ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "•",
                                            style = typography.bodySmall,
                                            color = colors.accentBright
                                        )
                                        Text(
                                            text = capability,
                                            style = typography.bodySmall,
                                            color = colors.secondaryText
                                        )
                                    }
                                }
                            }
                        }

                        if (module.state != ModuleState.AVAILABLE) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shapes.cornerMedium)
                                    .background(colors.surface.copy(alpha = 0.65f))
                                    .border(borders.subtle, shapes.cornerMedium)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = module.statusReason
                                        ?: "Part of the expanding VOID ecosystem. This sector is not yet active for direct navigation.",
                                    style = typography.bodySmall,
                                    color = colors.mutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = colors.borderSubtle.copy(alpha = 0.5f)
                    )

                    // Sticky bottom action bar (always visible without scrolling)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (module.supportsDashboardPinning) {
                            OutlinedButton(
                                onClick = onTogglePin,
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("toggle_pin_button"),
                                shape = shapes.button,
                                border = if (isPinned) borders.accent else borders.subtle,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.primaryText
                                )
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Default.Check else Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPinned) "Pinned" else "Pin",
                                    style = typography.labelLarge
                                )
                            }
                        }

                        when {
                            module.isNavigable && onOpenModule != null -> {
                                Button(
                                    onClick = {
                                        onOpenModule(module)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("open_module_button"),
                                    shape = shapes.button,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentBright,
                                        contentColor = onAccentColor
                                    )
                                ) {
                                    Text(
                                        text = "Open",
                                        style = typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            module.state == ModuleState.REQUIRES_SETUP && onSetupModule != null -> {
                                Button(
                                    onClick = {
                                        onSetupModule(module)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("setup_module_button"),
                                    shape = shapes.button,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentBright,
                                        contentColor = onAccentColor
                                    )
                                ) {
                                    Text(
                                        text = "Setup",
                                        style = typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            else -> {
                                Button(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("close_module_dialog"),
                                    shape = shapes.button,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.elevatedSurface,
                                        contentColor = colors.primaryText
                                    ),
                                    border = BorderStroke(1.dp, colors.borderSubtle)
                                ) {
                                    Text(
                                        text = "Return",
                                        style = typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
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
