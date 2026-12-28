package com.example.core.ui.module

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Functional readiness state for a VOID module.
 * Clearly distinguishes operational destinations from planned or unavailable sectors.
 */
enum class ModuleState(val badgeLabel: String) {
    AVAILABLE("ACTIVE"),
    COMING_SOON("SOON"),
    UNAVAILABLE("UNAVAILABLE"),
    REQUIRES_SETUP("SETUP"),
    DISABLED("DISABLED")
}

/**
 * Conceptual grouping of VOID sectors across the ecosystem.
 */
enum class ModuleCategory(val displayName: String) {
    CORE("Core Systems"),
    SOCIAL("Social & Messaging"),
    COMMUNITY("Communities"),
    CULTURE("Culture & Media"),
    EXPLORATION("World & Places"),
    CREATIVE("Craft & Creativity"),
    LIFESTYLE("Daily & Events"),
    UTILITY("Studio & Utility")
}

/**
 * Canonical discovery interest tags users can opt into for World recommendations.
 */
object VoidInterestTags {
    val ALL = listOf(
        "Social",
        "Community",
        "Creativity",
        "Culture",
        "Exploration",
        "Lifestyle",
        "Utility"
    )
}

/**
 * Reusable representation of a VOID Module / World Sector with rich discovery metadata.
 */
@Immutable
data class VoidModule(
    val id: String,
    val displayName: String,
    val icon: ImageVector,
    val description: String,
    val category: ModuleCategory,
    val state: ModuleState,
    val route: String,
    val isPinned: Boolean = false,
    val isVisible: Boolean = true,
    val order: Int = 0,
    val capabilities: List<String> = emptyList(),
    val statusReason: String? = null,
    val previewSummary: String? = null,
    val interestTags: List<String> = emptyList(),
    val supportsDashboardPinning: Boolean = true
) {
    val isNavigable: Boolean
        get() = state == ModuleState.AVAILABLE && route.isNotBlank()
}

/**
 * Canonical registry of VOID modules.
 * Only modules backed by real, implemented destinations are marked as [ModuleState.AVAILABLE].
 * Planned or unimplemented sectors are clearly identified as [ModuleState.COMING_SOON].
 */
object VoidModuleRegistry {

    val WORLD = VoidModule(
        id = "world",
        displayName = "World",
        icon = Icons.Default.Explore,
        description = "Discover the expansive sectors, communities, and environments across VOID.",
        category = ModuleCategory.CORE,
        state = ModuleState.AVAILABLE,
        route = "world",
        isPinned = true,
        order = 0,
        capabilities = listOf(
            "Browse ecosystem modules by category",
            "Discover active communities and circles",
            "Inspect sector readiness and capabilities",
            "Personalize discovery recommendations"
        ),
        previewSummary = "Exploratory ecosystem index connecting active spaces and upcoming territories.",
        interestTags = listOf("Exploration", "Community")
    )

    val FEED = VoidModule(
        id = "feed",
        displayName = "Feed",
        icon = Icons.Default.Home,
        description = "Live chronological pulse of human presence, stories, and shared thoughts.",
        category = ModuleCategory.CORE,
        state = ModuleState.AVAILABLE,
        route = "feed",
        isPinned = true,
        order = 1,
        capabilities = listOf(
            "Chronological stream of posts and echoes",
            "Interactive story orbits",
            "Compose thoughts and reply threads"
        ),
        previewSummary = "Real-time social stream with stories and threaded conversations.",
        interestTags = listOf("Social")
    )

    val DASHBOARD = VoidModule(
        id = "dashboard",
        displayName = "Dashboard",
        icon = Icons.Default.Star,
        description = "Your personal command view, configurable widgets, and active signals.",
        category = ModuleCategory.CORE,
        state = ModuleState.AVAILABLE,
        route = "dashboard",
        isPinned = true,
        order = 2,
        capabilities = listOf(
            "Modular, customizable widget workspace",
            "Quick access to pinned sectors",
            "Personal entry-point preference controls"
        ),
        previewSummary = "Personalized workspace organized around your activity and pinned tools.",
        interestTags = listOf("Utility", "Social")
    )

    val COMMUNITIES = VoidModule(
        id = "communities",
        displayName = "Communities",
        icon = Icons.Default.Person,
        description = "Topic-driven councils, public enclaves, and collective circles inside VOID.",
        category = ModuleCategory.COMMUNITY,
        state = ModuleState.AVAILABLE,
        route = "communities",
        isPinned = false,
        order = 3,
        capabilities = listOf(
            "Discover public communities and private groups",
            "Join enclaves or request private membership",
            "Inspect community posts, rules, and voyager roster"
        ),
        previewSummary = "Active circles including VOID Sentinels, Astral Cartography, and Quantum Forge.",
        interestTags = listOf("Community", "Social")
    )

    val MESSAGING = VoidModule(
        id = "messaging",
        displayName = "Messages",
        icon = Icons.Default.Email,
        description = "Direct conversations and private signal threads with connected users.",
        category = ModuleCategory.SOCIAL,
        state = ModuleState.AVAILABLE,
        route = "conversations",
        isPinned = false,
        order = 4,
        capabilities = listOf(
            "Direct one-to-one message threads",
            "Recent conversation overview",
            "Paginated chat history"
        ),
        previewSummary = "Private direct messaging channel connected to user profiles.",
        interestTags = listOf("Social")
    )

    val CHARACTER_STUDIO = VoidModule(
        id = "character_studio",
        displayName = "Vessel Studio",
        icon = Icons.Default.Face,
        description = "Sculpt and customize your 3D geometric VOID vessel and animation posture.",
        category = ModuleCategory.CREATIVE,
        state = ModuleState.AVAILABLE,
        route = "character_editor",
        isPinned = false,
        order = 5,
        capabilities = listOf(
            "3D procedural vessel customization",
            "Body, head, limb, clothing, and material controls",
            "Preset vessels with undo/redo history"
        ),
        previewSummary = "Interactive 3D character creator integrated with your VOID profile.",
        interestTags = listOf("Creativity")
    )

    val CUSTOMIZATION = VoidModule(
        id = "customization_studio",
        displayName = "Customization",
        icon = Icons.Default.Settings,
        description = "Configure themes, glass depth, density, motion, and personal visual presets.",
        category = ModuleCategory.UTILITY,
        state = ModuleState.AVAILABLE,
        route = "customization_studio",
        isPinned = false,
        order = 6,
        capabilities = listOf(
            "Night Forest, Sky, and custom user-built themes",
            "Glass opacity, borders, density, and motion controls",
            "Identity snapshots and preset management"
        ),
        previewSummary = "Centralized control studio shaping the look and feel of VOID.",
        interestTags = listOf("Utility", "Creativity")
    )

    val WEATHER = VoidModule(
        id = "weather",
        displayName = "Weather",
        icon = Icons.Default.Info,
        description = "Atmospheric conditions, barometric rhythms, and environmental forecasts.",
        category = ModuleCategory.LIFESTYLE,
        state = ModuleState.COMING_SOON,
        route = "module/weather",
        isPinned = true,
        order = 7,
        capabilities = listOf(
            "Local barometric & sky telemetry",
            "Environmental theme synchronization"
        ),
        statusReason = "Live meteorological feed integration is scheduled for an upcoming release.",
        interestTags = listOf("Lifestyle", "Exploration")
    )

    val MOVIES = VoidModule(
        id = "movies",
        displayName = "Movies",
        icon = Icons.Default.PlayArrow,
        description = "Cinematic archives, critique threads, and nocturnal screenings.",
        category = ModuleCategory.CULTURE,
        state = ModuleState.COMING_SOON,
        route = "module/movies",
        isPinned = true,
        order = 8,
        capabilities = listOf(
            "Curated film archives & watchlists",
            "Community screening discussions"
        ),
        statusReason = "Media catalog and screening room services are currently in development.",
        interestTags = listOf("Culture")
    )

    val PLACES = VoidModule(
        id = "places",
        displayName = "Places",
        icon = Icons.Default.Place,
        description = "Geographic coordinates, quiet spots, and architectural landmarks.",
        category = ModuleCategory.EXPLORATION,
        state = ModuleState.COMING_SOON,
        route = "module/places",
        order = 9,
        capabilities = listOf(
            "Curated coordinate logs",
            "Architectural & quiet-space notes"
        ),
        statusReason = "Spatial directory and map layers are not yet provisioned.",
        interestTags = listOf("Exploration")
    )

    val FOOD = VoidModule(
        id = "food",
        displayName = "Food",
        icon = Icons.Default.Favorite,
        description = "Culinary discoveries, local recipes, and nighttime dining spots.",
        category = ModuleCategory.LIFESTYLE,
        state = ModuleState.COMING_SOON,
        route = "module/food",
        order = 10,
        capabilities = listOf(
            "Shared recipe notebooks",
            "Local culinary recommendations"
        ),
        statusReason = "Culinary archive collections are currently in preparation.",
        interestTags = listOf("Lifestyle")
    )

    val TRAVEL = VoidModule(
        id = "travel",
        displayName = "Travel",
        icon = Icons.Default.Explore,
        description = "Expedition logs, train lines, remote cabins, and quiet highways.",
        category = ModuleCategory.EXPLORATION,
        state = ModuleState.COMING_SOON,
        route = "module/travel",
        order = 11,
        capabilities = listOf(
            "Route journals & transit notes",
            "Shared field dispatches"
        ),
        statusReason = "Itinerary & dispatch logs are scheduled for a future milestone.",
        interestTags = listOf("Exploration", "Lifestyle")
    )

    val PHOTOGRAPHY = VoidModule(
        id = "photography",
        displayName = "Photography",
        icon = Icons.Default.Face,
        description = "Visual documentation, chiaroscuro exposures, and monochrome galleries.",
        category = ModuleCategory.CREATIVE,
        state = ModuleState.COMING_SOON,
        route = "module/photography",
        order = 12,
        capabilities = listOf(
            "High-contrast gallery streams",
            "Exposure & lens metadata"
        ),
        statusReason = "Dedicated media gallery pipelines are under development.",
        interestTags = listOf("Creativity", "Culture")
    )

    val PROGRAMMING = VoidModule(
        id = "programming",
        displayName = "Programming",
        icon = Icons.Default.Build,
        description = "Code snippets, compiler thoughts, system design, and terminal crafts.",
        category = ModuleCategory.CREATIVE,
        state = ModuleState.COMING_SOON,
        route = "module/programming",
        order = 13,
        capabilities = listOf(
            "Syntax-highlighted technical notes",
            "Architecture & engineering circles"
        ),
        statusReason = "Code sandbox and snippet formatting tools are in preparation.",
        interestTags = listOf("Creativity", "Utility")
    )

    val BOOKS = VoidModule(
        id = "books",
        displayName = "Books",
        icon = Icons.AutoMirrored.Filled.List,
        description = "Quiet reading rooms, philosophical texts, poetry, and book reflections.",
        category = ModuleCategory.CULTURE,
        state = ModuleState.COMING_SOON,
        route = "module/books",
        order = 14,
        capabilities = listOf(
            "Reading logs & marginalia",
            "Slow-paced book discussion circles"
        ),
        statusReason = "Reading room shelves and catalog indexing are coming soon.",
        interestTags = listOf("Culture")
    )

    val GAMING = VoidModule(
        id = "gaming",
        displayName = "Gaming",
        icon = Icons.Default.PlayArrow,
        description = "Interactive simulations, indie mechanics, and atmospheric worlds.",
        category = ModuleCategory.CULTURE,
        state = ModuleState.COMING_SOON,
        route = "module/gaming",
        order = 15,
        capabilities = listOf(
            "Interactive world journals",
            "Co-op session coordination"
        ),
        statusReason = "Interactive simulation directories are currently in development.",
        interestTags = listOf("Culture")
    )

    val EVENTS = VoidModule(
        id = "events",
        displayName = "Events",
        icon = Icons.Default.DateRange,
        description = "Gatherings, celestial observations, exhibits, and community circles.",
        category = ModuleCategory.LIFESTYLE,
        state = ModuleState.COMING_SOON,
        route = "module/events",
        order = 16,
        capabilities = listOf(
            "Shared calendar & observation notices",
            "Community circle RSVPs"
        ),
        statusReason = "Event scheduling and real-time calendar sync are not yet active.",
        interestTags = listOf("Lifestyle", "Community")
    )

    val SHOPPING = VoidModule(
        id = "shopping",
        displayName = "Shopping",
        icon = Icons.Default.ShoppingCart,
        description = "Artifacts, durable gear, analog cameras, and sustainable essentials.",
        category = ModuleCategory.LIFESTYLE,
        state = ModuleState.COMING_SOON,
        route = "module/shopping",
        order = 17,
        capabilities = listOf(
            "Curated artifact directories",
            "Independent maker spotlights"
        ),
        statusReason = "Curated catalog listings are planned for a later phase.",
        interestTags = listOf("Lifestyle")
    )

    val allModules: List<VoidModule> = listOf(
        WORLD,
        FEED,
        DASHBOARD,
        COMMUNITIES,
        MESSAGING,
        CHARACTER_STUDIO,
        CUSTOMIZATION,
        WEATHER,
        MOVIES,
        PLACES,
        FOOD,
        TRAVEL,
        PHOTOGRAPHY,
        PROGRAMMING,
        BOOKS,
        GAMING,
        EVENTS,
        SHOPPING
    )

    fun findById(id: String): VoidModule? {
        return allModules.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    fun availableModules(): List<VoidModule> {
        return allModules.filter { it.state == ModuleState.AVAILABLE }
    }
}
