package com.example

import com.example.core.ui.module.ModuleCategory
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModuleRegistry
import com.example.data.settings.ModulePreferencesState
import com.example.data.settings.PrimaryEntryPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test suite for VOID UI-3A: World, Dashboard, and Module Architecture.
 */
class ModuleAndWorldUnitTest {

    // -------------------------------------------------------------
    // 1. MODULE REGISTRY COMPLETENESS & CANONICAL MODULES
    // -------------------------------------------------------------

    @Test
    fun moduleRegistry_containsAllRequiredModules() {
        val all = VoidModuleRegistry.allModules
        val ids = all.map { it.id }

        // Canonical module registry verification
        val expectedModules = listOf(
            "world",
            "feed",
            "dashboard",
            "weather",
            "movies",
            "places",
            "food",
            "travel",
            "photography",
            "programming",
            "books",
            "gaming",
            "events",
            "shopping",
            "communities"
        )

        for (expected in expectedModules) {
            assertTrue("Registry must contain module '$expected'", ids.contains(expected))
            val module = VoidModuleRegistry.findById(expected)
            assertNotNull("Module '$expected' must be resolvable via findById", module)
            assertTrue("Display name cannot be empty", module!!.displayName.isNotBlank())
            assertTrue("Description cannot be empty", module.description.isNotBlank())
            assertNotNull("Icon must be defined", module.icon)
            assertNotNull("Category must be defined", module.category)
        }
    }

    // -------------------------------------------------------------
    // 2. HONEST READINESS STATES (NO FAKE FUNCTIONALITY)
    // -------------------------------------------------------------

    @Test
    fun moduleStates_onlyRealImplementedSectionsAreAvailable() {
        // Real implemented sections are AVAILABLE
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.FEED.state)
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.WORLD.state)
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.DASHBOARD.state)
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.COMMUNITIES.state)
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.MESSAGING.state)
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.CHARACTER_STUDIO.state)
        assertEquals(ModuleState.AVAILABLE, VoidModuleRegistry.CUSTOMIZATION.state)

        // All other future sectors MUST be marked as COMING_SOON
        val futureModules = listOf(
            VoidModuleRegistry.WEATHER,
            VoidModuleRegistry.MOVIES,
            VoidModuleRegistry.PLACES,
            VoidModuleRegistry.FOOD,
            VoidModuleRegistry.TRAVEL,
            VoidModuleRegistry.PHOTOGRAPHY,
            VoidModuleRegistry.PROGRAMMING,
            VoidModuleRegistry.BOOKS,
            VoidModuleRegistry.GAMING,
            VoidModuleRegistry.EVENTS,
            VoidModuleRegistry.SHOPPING
        )

        for (future in futureModules) {
            assertEquals(
                "Future sector '${future.displayName}' must be COMING_SOON to prevent fake functionality",
                ModuleState.COMING_SOON,
                future.state
            )
        }
    }

    // -------------------------------------------------------------
    // 3. CATEGORIES ARCHITECTURE
    // -------------------------------------------------------------

    @Test
    fun moduleCategories_areWellDistributed() {
        val categories = ModuleCategory.entries
        assertTrue(categories.contains(ModuleCategory.CORE))
        assertTrue(categories.contains(ModuleCategory.CULTURE))
        assertTrue(categories.contains(ModuleCategory.EXPLORATION))
        assertTrue(categories.contains(ModuleCategory.CREATIVE))
        assertTrue(categories.contains(ModuleCategory.LIFESTYLE))

        for (cat in categories) {
            val count = VoidModuleRegistry.allModules.count { it.category == cat }
            assertTrue("Category '${cat.displayName}' must contain at least one module", count > 0)
        }
    }

    // -------------------------------------------------------------
    // 4. DYNAMIC MODULE TAB RAIL FILTERING & PREFERENCES
    // -------------------------------------------------------------

    @Test
    fun modulePreferencesState_resolvesTabRailModulesCorrectly() {
        val state = ModulePreferencesState(
            primaryEntryPoint = PrimaryEntryPoint.WORLD,
            pinnedModuleIds = setOf("world", "feed", "dashboard", "weather"),
            hiddenModuleIds = emptySet()
        )

        val railModules = state.resolveTabRailModules()
        val railIds = railModules.map { it.id }

        // Must contain all pinned modules
        assertEquals(4, railModules.size)
        assertTrue(railIds.contains("world"))
        assertTrue(railIds.contains("feed"))
        assertTrue(railIds.contains("dashboard"))
        assertTrue(railIds.contains("weather"))
    }

    @Test
    fun modulePreferencesState_excludesHiddenModulesFromTabRail() {
        val state = ModulePreferencesState(
            primaryEntryPoint = PrimaryEntryPoint.WORLD,
            pinnedModuleIds = setOf("world", "feed", "dashboard", "weather"),
            hiddenModuleIds = setOf("weather") // Weather is hidden by user
        )

        val railModules = state.resolveTabRailModules()
        val railIds = railModules.map { it.id }

        assertEquals(3, railModules.size)
        assertFalse("Hidden module must not appear in tab rail", railIds.contains("weather"))
    }

    // -------------------------------------------------------------
    // 5. PRIMARY ENTRY POINT PREFERENCE MODEL
    // -------------------------------------------------------------

    @Test
    fun primaryEntryPoint_supportsWorldDashboardFeed() {
        val entries = PrimaryEntryPoint.entries
        assertTrue(entries.contains(PrimaryEntryPoint.WORLD))
        assertTrue(entries.contains(PrimaryEntryPoint.DASHBOARD))
        assertTrue(entries.contains(PrimaryEntryPoint.FEED))

        assertEquals("world", PrimaryEntryPoint.WORLD.route)
        assertEquals("dashboard", PrimaryEntryPoint.DASHBOARD.route)
        assertEquals("feed", PrimaryEntryPoint.FEED.route)
    }
}
