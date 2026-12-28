package com.example.core.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.theme.LocalVoidColors

/**
 * VOID Dynamic Module Tab Rail
 *
 * Horizontal scrollable rail presenting user-selected and active sectors of VOID.
 * Built with dark smoked glass, refined typography, responsive touch targets,
 * and centralized motion awareness.
 */
@Composable
fun VoidModuleTabRail(
    modules: List<VoidModule>,
    selectedModuleId: String,
    onModuleSelected: (VoidModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Smoothly scroll to selected item if offscreen
    LaunchedEffect(selectedModuleId) {
        val selectedIndex = modules.indexOfFirst { it.id == selectedModuleId }
        if (selectedIndex >= 0) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("void_module_tab_rail"),
        contentAlignment = Alignment.CenterStart
    ) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(
                items = modules,
                key = { it.id }
            ) { module ->
                ModuleTabItem(
                    module = module,
                    isSelected = (module.id == selectedModuleId),
                    onClick = { onModuleSelected(module) }
                )
            }
        }
    }
}

@Composable
private fun ModuleTabItem(
    module: VoidModule,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalVoidColors.current
    val motion = LocalVoidMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val itemShape = RoundedCornerShape(16.dp)
    val isDark = colors.isDark

    val pillBackground = when {
        isSelected -> if (isDark) Color.White.copy(alpha = 0.09f) else colors.accent.copy(alpha = 0.14f)
        else -> Color.Transparent
    }

    val itemBorder = when {
        isSelected -> BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.22f) else colors.accentBright.copy(alpha = 0.35f))
        else -> null
    }

    val contentColor = when {
        isSelected -> colors.primaryText
        module.state == ModuleState.COMING_SOON -> colors.mutedText
        else -> colors.secondaryText
    }

    val animatedIndicatorWidth by animateDpAsState(
        targetValue = if (isSelected) 16.dp else 0.dp,
        animationSpec = motion.springSpec(),
        label = "TabIndicatorWidth"
    )

    Box(
        modifier = modifier
            .sizeIn(minHeight = 48.dp, minWidth = 48.dp)
            .clip(itemShape)
            .background(pillBackground)
            .then(
                if (itemBorder != null) Modifier.border(itemBorder, itemShape) else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.primaryText),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = "${module.displayName} Sector, ${if (module.state == ModuleState.COMING_SOON) "in development, " else ""}${if (isSelected) "selected" else "not selected"}"
            }
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("module_tab_${module.id}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = module.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(15.dp)
                )

                Text(
                    text = module.displayName.uppercase(),
                    color = contentColor,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = 0.8.sp
                )

                // Discreet status chip for upcoming sectors
                if (module.state == ModuleState.COMING_SOON) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "SOON",
                            color = colors.mutedText,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Non-color geometric selection micro-pill indicator
            Box(
                modifier = Modifier
                    .height(2.dp)
                    .width(animatedIndicatorWidth)
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        if (isSelected) {
                            if (isDark) Color.White.copy(alpha = 0.85f) else colors.accentBright
                        } else Color.Transparent
                    )
            )
        }
    }
}

