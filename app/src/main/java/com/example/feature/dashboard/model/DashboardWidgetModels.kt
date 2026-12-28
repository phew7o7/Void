package com.example.feature.dashboard.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Supported Dashboard widget types.
 * Every widget type is backed strictly by real application state or repositories.
 */
enum class DashboardWidgetType {
    PINNED_MODULES,
    LATEST_POSTS,
    JOINED_COMMUNITIES,
    NOTIFICATIONS_OVERVIEW,
    RECENT_CONVERSATIONS,
    ENTRY_POINT_SELECTOR,
    WORLD_EXPLORER_OVERVIEW,
    PERSONAL_PRESENCE
}

/**
 * Supported spatial size options for Dashboard widgets.
 */
enum class DashboardWidgetSize(val displayName: String) {
    COMPACT("Compact"),
    STANDARD("Standard"),
    EXPANDED("Expanded")
}

/**
 * Per-instance widget preferences.
 */
@Immutable
data class DashboardWidgetConfig(
    val itemLimit: Int = 2,
    val showSecondaryMetadata: Boolean = true,
    val customTitle: String? = null
) {
    fun clampedLimit(min: Int = 1, max: Int = 5): Int = itemLimit.coerceIn(min, max)
}

/**
 * Static definition describing a widget's capabilities and edit options.
 */
@Immutable
data class DashboardWidgetDefinition(
    val type: DashboardWidgetType,
    val title: String,
    val description: String,
    val categoryLabel: String,
    val icon: ImageVector,
    val supportedSizes: List<DashboardWidgetSize>,
    val defaultSize: DashboardWidgetSize,
    val defaultItemLimit: Int = 2,
    val supportsItemLimit: Boolean = false,
    val minItemLimit: Int = 1,
    val maxItemLimit: Int = 4,
    val supportsMetadataToggle: Boolean = true,
    val maxInstances: Int = 1
)

/**
 * Persisted or draft instance of a widget placed on a user's Dashboard.
 */
@Immutable
data class DashboardWidgetInstance(
    val instanceId: String,
    val type: DashboardWidgetType,
    val order: Int,
    val isVisible: Boolean = true,
    val size: DashboardWidgetSize = DashboardWidgetSize.STANDARD,
    val config: DashboardWidgetConfig = DashboardWidgetConfig()
)

/**
 * Complete Dashboard layout state for a user.
 */
@Immutable
data class DashboardLayout(
    val version: Int = CURRENT_VERSION,
    val widgets: List<DashboardWidgetInstance> = defaultWidgets()
) {
    fun normalized(): DashboardLayout {
        val sorted = widgets.sortedBy { it.order }
            .mapIndexed { index, instance -> instance.copy(order = index) }
        return copy(widgets = sorted)
    }

    fun visibleWidgets(): List<DashboardWidgetInstance> {
        return widgets.filter { it.isVisible }.sortedBy { it.order }
    }

    companion object {
        const val CURRENT_VERSION = 1

        fun defaultWidgets(): List<DashboardWidgetInstance> = listOf(
            DashboardWidgetInstance(
                instanceId = "widget_pinned_modules",
                type = DashboardWidgetType.PINNED_MODULES,
                order = 0,
                isVisible = true,
                size = DashboardWidgetSize.STANDARD,
                config = DashboardWidgetConfig(itemLimit = 5, showSecondaryMetadata = true)
            ),
            DashboardWidgetInstance(
                instanceId = "widget_latest_posts",
                type = DashboardWidgetType.LATEST_POSTS,
                order = 1,
                isVisible = true,
                size = DashboardWidgetSize.STANDARD,
                config = DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = true)
            ),
            DashboardWidgetInstance(
                instanceId = "widget_joined_communities",
                type = DashboardWidgetType.JOINED_COMMUNITIES,
                order = 2,
                isVisible = true,
                size = DashboardWidgetSize.STANDARD,
                config = DashboardWidgetConfig(itemLimit = 3, showSecondaryMetadata = true)
            ),
            DashboardWidgetInstance(
                instanceId = "widget_notifications_overview",
                type = DashboardWidgetType.NOTIFICATIONS_OVERVIEW,
                order = 3,
                isVisible = true,
                size = DashboardWidgetSize.COMPACT,
                config = DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = true)
            ),
            DashboardWidgetInstance(
                instanceId = "widget_recent_conversations",
                type = DashboardWidgetType.RECENT_CONVERSATIONS,
                order = 4,
                isVisible = true,
                size = DashboardWidgetSize.COMPACT,
                config = DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = true)
            ),
            DashboardWidgetInstance(
                instanceId = "widget_entry_point_selector",
                type = DashboardWidgetType.ENTRY_POINT_SELECTOR,
                order = 5,
                isVisible = true,
                size = DashboardWidgetSize.STANDARD,
                config = DashboardWidgetConfig(showSecondaryMetadata = true)
            ),
            DashboardWidgetInstance(
                instanceId = "widget_world_explorer_overview",
                type = DashboardWidgetType.WORLD_EXPLORER_OVERVIEW,
                order = 6,
                isVisible = true,
                size = DashboardWidgetSize.COMPACT,
                config = DashboardWidgetConfig(showSecondaryMetadata = true)
            )
        )

        fun defaultLayout(): DashboardLayout = DashboardLayout(
            version = CURRENT_VERSION,
            widgets = defaultWidgets()
        )
    }
}

/**
 * Canonical registry mapping [DashboardWidgetType] to its [DashboardWidgetDefinition].
 */
object DashboardWidgetRegistry {

    val definitions: List<DashboardWidgetDefinition> = listOf(
        DashboardWidgetDefinition(
            type = DashboardWidgetType.PINNED_MODULES,
            title = "Pinned Sectors",
            description = "Quick shortcuts to your pinned VOID modules and active workspaces.",
            categoryLabel = "Navigation",
            icon = Icons.Default.Star,
            supportedSizes = listOf(DashboardWidgetSize.COMPACT, DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.STANDARD,
            defaultItemLimit = 5,
            supportsItemLimit = true,
            minItemLimit = 2,
            maxItemLimit = 8,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.LATEST_POSTS,
            title = "Latest Pulse",
            description = "Recent thoughts and echoes from your chronological VOID feed.",
            categoryLabel = "Social Activity",
            icon = Icons.Default.Home,
            supportedSizes = listOf(
                DashboardWidgetSize.COMPACT,
                DashboardWidgetSize.STANDARD,
                DashboardWidgetSize.EXPANDED
            ),
            defaultSize = DashboardWidgetSize.STANDARD,
            defaultItemLimit = 2,
            supportsItemLimit = true,
            minItemLimit = 1,
            maxItemLimit = 4,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.JOINED_COMMUNITIES,
            title = "Your Communities",
            description = "Circles you have joined plus quick jump links into active hubs.",
            categoryLabel = "Communities",
            icon = Icons.Default.Person,
            supportedSizes = listOf(DashboardWidgetSize.COMPACT, DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.STANDARD,
            defaultItemLimit = 3,
            supportsItemLimit = true,
            minItemLimit = 1,
            maxItemLimit = 4,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.NOTIFICATIONS_OVERVIEW,
            title = "Signals & Alerts",
            description = "Unread notification count and preview of your latest alerts.",
            categoryLabel = "Activity",
            icon = Icons.Default.Notifications,
            supportedSizes = listOf(DashboardWidgetSize.COMPACT, DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.COMPACT,
            defaultItemLimit = 2,
            supportsItemLimit = true,
            minItemLimit = 1,
            maxItemLimit = 3,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.RECENT_CONVERSATIONS,
            title = "Direct Transmissions",
            description = "Jump back into your active one-to-one message threads.",
            categoryLabel = "Messaging",
            icon = Icons.Default.Email,
            supportedSizes = listOf(DashboardWidgetSize.COMPACT, DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.COMPACT,
            defaultItemLimit = 2,
            supportsItemLimit = true,
            minItemLimit = 1,
            maxItemLimit = 3,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.ENTRY_POINT_SELECTOR,
            title = "Preferred VOID Entry",
            description = "Choose whether VOID opens into World, Dashboard, or Feed.",
            categoryLabel = "System",
            icon = Icons.Default.Settings,
            supportedSizes = listOf(DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.STANDARD,
            supportsItemLimit = false,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.WORLD_EXPLORER_OVERVIEW,
            title = "Sector Map Telemetry",
            description = "Live breakdown of active and expanding VOID World sectors.",
            categoryLabel = "Discovery",
            icon = Icons.Default.Explore,
            supportedSizes = listOf(DashboardWidgetSize.COMPACT, DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.COMPACT,
            supportsItemLimit = false,
            supportsMetadataToggle = true
        ),
        DashboardWidgetDefinition(
            type = DashboardWidgetType.PERSONAL_PRESENCE,
            title = "Identity & Studio",
            description = "Direct shortcuts to your 3D Vessel Studio and Customization Studio.",
            categoryLabel = "Personal",
            icon = Icons.Default.Person,
            supportedSizes = listOf(DashboardWidgetSize.COMPACT, DashboardWidgetSize.STANDARD),
            defaultSize = DashboardWidgetSize.STANDARD,
            supportsItemLimit = false,
            supportsMetadataToggle = true
        )
    )

    fun definitionFor(type: DashboardWidgetType): DashboardWidgetDefinition {
        return definitions.first { it.type == type }
    }
}
