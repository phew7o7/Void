package com.example.feature.world

import androidx.compose.runtime.Composable
import com.example.core.ui.module.ModuleDetailDialog
import com.example.core.ui.module.VoidModule

/**
 * Compatibility wrapper delegating to [ModuleDetailDialog] so existing callers
 * retain full behavior while sharing the enriched VOID module detail experience.
 */
@Composable
fun ComingSoonModuleDialog(
    module: VoidModule,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onOpenModule: ((VoidModule) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ModuleDetailDialog(
        module = module,
        isPinned = isPinned,
        onTogglePin = onTogglePin,
        onOpenModule = onOpenModule,
        onDismiss = onDismiss
    )
}
