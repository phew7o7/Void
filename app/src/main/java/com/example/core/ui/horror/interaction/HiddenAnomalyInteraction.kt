package com.example.core.ui.horror.interaction

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.LocalHorrorState

/**
 * Safe Modifier abstraction for discovering hidden ARG clues on non-critical decorative elements.
 *
 * Rules:
 * - Never applied to navigation, authentication, or settings controls.
 * - Inactive at Horror Level 0.
 * - Activates only when user HorrorLevel >= [minimumLevel].
 */
fun Modifier.hiddenAnomalyDiscovery(
    minimumLevel: HorrorLevel = HorrorLevel.UNEASY,
    onTriggerDiscovery: () -> Unit
): Modifier = composed {
    val horrorState = LocalHorrorState.current
    if (horrorState.level.isAtLeast(minimumLevel)) {
        this.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null, // Restrained, no jarring flash
            role = Role.Button,
            onClick = onTriggerDiscovery
        )
    } else {
        this
    }
}
