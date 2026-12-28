package com.example

import android.content.Context
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorEngine
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.module.ModuleCategory
import com.example.core.ui.module.ModuleDetailDialog
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModuleRegistry
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.motion.VoidMotion
import com.example.core.ui.theme.LayoutDensity
import com.example.core.ui.theme.VoidTheme
import com.example.data.settings.ModulePreferences
import com.example.data.settings.ModulePreferencesState
import com.example.domain.model.Post
import com.example.domain.model.User
import com.example.feature.community.repository.LocalCommunityRepository
import com.example.feature.dashboard.DashboardContent
import com.example.feature.dashboard.DashboardUiState
import com.example.feature.dashboard.DashboardViewModel
import com.example.feature.dashboard.model.DashboardLayout
import com.example.feature.dashboard.model.DashboardWidgetConfig
import com.example.feature.dashboard.model.DashboardWidgetInstance
import com.example.feature.dashboard.model.DashboardWidgetRegistry
import com.example.feature.dashboard.model.DashboardWidgetSize
import com.example.feature.dashboard.model.DashboardWidgetType
import com.example.feature.dashboard.repository.LocalDashboardLayoutRepository
import com.example.feature.dashboard.widgets.WidgetConfigDialog
import com.example.feature.world.WorldContent
import com.example.feature.world.WorldUiState
import com.example.feature.world.WorldViewModel
import com.example.feature.world.discovery.WorldDiscoveryEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardAndWorldExpansionUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("void_dashboard_layout", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("void_module_preferences", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------
    // 1. DASHBOARD WIDGET REGISTRY & REAL-DATA GUARANTEES
    // -------------------------------------------------------------

    @Test
    fun widgetRegistry_allWidgetTypesRegisteredWithValidMetadata() {
        DashboardWidgetType.entries.forEach { type ->
            val def = DashboardWidgetRegistry.definitionFor(type)
            assertTrue(def.title.isNotBlank())
            assertTrue(def.description.isNotBlank())
            assertTrue(def.supportedSizes.isNotEmpty())
            assertTrue(def.supportedSizes.contains(def.defaultSize))
        }
    }

    @Test
    fun dashboardViewModel_editAddRemoveReorderResizeAndCancel() = runTest {
        val repo = LocalDashboardLayoutRepository(context)
        val commRepo = LocalCommunityRepository()
        val vm = DashboardViewModel(
            userId = "user_alpha",
            layoutRepository = repo,
            communityRepository = commRepo,
            conversationRepository = null
        )

        val initialCount = vm.uiState.value.savedLayout.widgets.size
        assertFalse(vm.uiState.value.isEditing)

        // Enter & cancel cleanly without edits -> no discard banner
        vm.enterEditMode()
        assertTrue(vm.uiState.value.isEditing)
        vm.cancelEditing()
        assertNull(vm.uiState.value.statusMessage)

        // Enter edit mode and add PERSONAL_PRESENCE
        vm.enterEditMode()
        vm.addWidget(DashboardWidgetType.PERSONAL_PRESENCE)
        assertEquals(initialCount + 1, vm.uiState.value.activeLayout.widgets.size)
        assertTrue(vm.uiState.value.hasUnsavedChanges)
        assertTrue(vm.uiState.value.statusMessage?.contains("Added") == true)

        val added = vm.uiState.value.activeLayout.widgets.last()
        assertEquals(DashboardWidgetType.PERSONAL_PRESENCE, added.type)

        // Move up
        vm.moveWidgetUp(added.instanceId)
        val newIndex = vm.uiState.value.activeLayout.widgets.indexOfFirst { it.instanceId == added.instanceId }
        assertEquals(initialCount - 1, newIndex)

        // Atomic resize & configure
        vm.updateWidgetSizeAndConfig(
            added.instanceId,
            DashboardWidgetSize.COMPACT,
            DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = false)
        )
        val updated = vm.uiState.value.activeLayout.widgets.first { it.instanceId == added.instanceId }
        assertEquals(DashboardWidgetSize.COMPACT, updated.size)
        assertEquals(2, updated.config.itemLimit)
        assertFalse(updated.config.showSecondaryMetadata)

        // Cancel editing discards unsaved changes and sets discard message
        vm.cancelEditing()
        assertFalse(vm.uiState.value.isEditing)
        assertEquals("Unsaved layout changes discarded.", vm.uiState.value.statusMessage)
        assertEquals(initialCount, vm.uiState.value.savedLayout.widgets.size)
        assertFalse(vm.uiState.value.savedLayout.widgets.any { it.type == DashboardWidgetType.PERSONAL_PRESENCE })

        // Re-enter edit mode, add and remove widget emits removal feedback
        vm.enterEditMode()
        vm.addWidget(DashboardWidgetType.PERSONAL_PRESENCE)
        val tempId = vm.uiState.value.activeLayout.widgets.last().instanceId
        vm.removeWidget(tempId)
        assertTrue(vm.uiState.value.statusMessage?.contains("Removed") == true)
        vm.cancelEditing()
    }

    @Test
    fun dashboardLayoutRepository_persistsAcrossReloadsAndRestoresDefault() = runTest {
        val repo1 = LocalDashboardLayoutRepository(context)
        val commRepo = LocalCommunityRepository()
        val vm1 = DashboardViewModel("user_persist", repo1, commRepo)

        vm1.enterEditMode()
        vm1.addWidget(DashboardWidgetType.PERSONAL_PRESENCE)
        val firstWidgetId = vm1.uiState.value.activeLayout.widgets.first().instanceId
        vm1.toggleWidgetVisibility(firstWidgetId)
        vm1.saveEditing()
        assertEquals("Dashboard layout saved.", vm1.uiState.value.statusMessage)

        // Reload via fresh repository instance (simulating app restart)
        val repo2 = LocalDashboardLayoutRepository(context)
        val reloaded = repo2.getLayout("user_persist")
        assertTrue(reloaded.widgets.any { it.type == DashboardWidgetType.PERSONAL_PRESENCE })
        assertFalse(reloaded.widgets.first { it.instanceId == firstWidgetId }.isVisible)

        // Restore default layout
        val vm2 = DashboardViewModel("user_persist", repo2, commRepo)
        vm2.restoreDefaultLayout()
        assertEquals("Dashboard restored to default layout.", vm2.uiState.value.statusMessage)
        val afterReset = repo2.getLayout("user_persist")
        assertEquals(DashboardLayout.defaultWidgets().size, afterReset.widgets.size)
        assertTrue(afterReset.widgets.all { it.isVisible })
    }

    // -------------------------------------------------------------
    // 2. MODULE REGISTRY HONESTY & PREFERENCES
    // -------------------------------------------------------------

    @Test
    fun moduleRegistry_availableVsNonAvailableHaveHonestMetadata() {
        VoidModuleRegistry.allModules.forEach { module ->
            assertTrue(module.capabilities.isNotEmpty())
            if (module.state != ModuleState.AVAILABLE) {
                assertFalse(module.isNavigable)
                assertNotNull("Non-available module ${module.id} must explain status", module.statusReason)
                assertTrue(module.statusReason!!.isNotBlank())
            } else {
                assertTrue(module.isNavigable)
            }
        }
    }

    @Test
    fun modulePreferences_persistsInterestsAndRecentModules() {
        val prefs1 = ModulePreferences(context)
        prefs1.toggleInterest("Creativity")
        prefs1.toggleInterest("Community")
        prefs1.recordModuleOpened("communities")
        prefs1.recordModuleOpened("character_studio")
        prefs1.setPersonalizeDiscovery(false)

        val prefs2 = ModulePreferences(context)
        val state = prefs2.state.value
        assertTrue(state.selectedInterests.contains("Creativity"))
        assertTrue(state.selectedInterests.contains("Community"))
        assertEquals(listOf("character_studio", "communities"), state.recentModuleIds)
        assertFalse(state.personalizeDiscovery)
    }

    // -------------------------------------------------------------
    // 3. WORLD DISCOVERY ENGINE & COMMUNITY DATA INTEGRITY
    // -------------------------------------------------------------

    @Test
    fun worldDiscoveryEngine_respectsInterestsAndUserOptOut() = runTest {
        val commRepo = LocalCommunityRepository()
        val realCommunities = commRepo.getCommunities().first()
        assertTrue(realCommunities.isNotEmpty())

        // With Creativity interest, Character Studio (AVAILABLE + Creativity) ranks in recommended modules
        val creativePrefs = ModulePreferencesState(
            pinnedModuleIds = setOf("world", "feed", "dashboard"),
            selectedInterests = setOf("Creativity"),
            personalizeDiscovery = true
        )
        val creativeRecs = WorldDiscoveryEngine.computeRecommendations(creativePrefs, realCommunities)
        assertTrue(creativeRecs.isPersonalized)
        assertTrue(creativeRecs.basisLabel.contains("Creativity"))
        assertTrue(creativeRecs.recommendedModules.any { it.id == VoidModuleRegistry.CHARACTER_STUDIO.id })

        // When user disables personalization, engine returns standard spotlight
        val optOutPrefs = creativePrefs.copy(personalizeDiscovery = false)
        val optOutRecs = WorldDiscoveryEngine.computeRecommendations(optOutPrefs, realCommunities)
        assertFalse(optOutRecs.isPersonalized)
        assertTrue(optOutRecs.basisLabel.contains("Personalization Off"))
    }

    @Test
    fun worldViewModel_filtersSearchCategoryActiveOnlyAndClearFilters() = runTest {
        val commRepo = LocalCommunityRepository()
        val worldVm = WorldViewModel("user_filter", commRepo)

        worldVm.updateSearchQuery("comm")
        val byQuery = worldVm.uiState.value.filteredModules()
        assertTrue(byQuery.any { it.id == "communities" })
        assertFalse(byQuery.any { it.id == "weather" })

        worldVm.updateSearchQuery("")
        worldVm.toggleOnlyAvailable()
        val availableOnly = worldVm.uiState.value.filteredModules()
        assertTrue(availableOnly.all { it.state == ModuleState.AVAILABLE })

        worldVm.selectCategory(ModuleCategory.CREATIVE)
        val creativeActive = worldVm.uiState.value.filteredModules()
        assertEquals(1, creativeActive.size)
        assertEquals(VoidModuleRegistry.CHARACTER_STUDIO.id, creativeActive.first().id)

        // One-tap clearFilters resets query, category, and availability filter
        worldVm.updateSearchQuery("nothingmatches")
        worldVm.clearFilters()
        assertEquals("", worldVm.uiState.value.searchQuery)
        assertNull(worldVm.uiState.value.selectedCategory)
        assertFalse(worldVm.uiState.value.onlyAvailableModules)
        assertEquals(VoidModuleRegistry.allModules.size, worldVm.uiState.value.filteredModules().size)
    }

    // -------------------------------------------------------------
    // 4. HORROR LEVEL 0 NORMALITY & MOTION SYSTEM TESTS
    // -------------------------------------------------------------

    @Test
    fun horrorLevelZero_producesNoDistortionOrTriggersOnWorldOrDashboard() {
        val engine = HorrorEngine()
        assertEquals(HorrorLevel.NORMAL, engine.state.value.level)
        assertEquals(0f, engine.state.value.distortionFactor, 0.001f)
        assertTrue(engine.evaluateTrigger(HorrorTrigger.OnScreenEnter("world")).isEmpty())
        assertTrue(engine.evaluateTrigger(HorrorTrigger.OnScreenEnter("dashboard")).isEmpty())
    }

    @Test
    fun voidMotion_respectsMotionLevelsIncludingSnapOnOff() {
        val offMotion = VoidMotion(level = MotionLevel.OFF)
        assertTrue(offMotion.fadeSpec<Float>() is SnapSpec)
        assertTrue(offMotion.finiteSpatialSpec<Float>() is SnapSpec)

        val reducedMotion = VoidMotion(level = MotionLevel.REDUCED)
        assertTrue(reducedMotion.fadeSpec<Float>() is TweenSpec)
        assertTrue(reducedMotion.finiteSpatialSpec<Float>() is TweenSpec)

        val normalMotion = VoidMotion(level = MotionLevel.NORMAL)
        assertTrue(normalMotion.finiteSpatialSpec<Float>() is SpringSpec)

        val enhancedMotion = VoidMotion(level = MotionLevel.ENHANCED)
        assertTrue(enhancedMotion.finiteSpatialSpec<Float>() is SpringSpec)
    }

    // -------------------------------------------------------------
    // 5. COMPOSE UI TESTS (ROBOLECTRIC)
    // -------------------------------------------------------------

    @Test
    fun dashboardContent_rendersWidgetsAndEditModeFlowAndStatusBanner() {
        var enteredEdit = false
        var saved = false
        var dismissedStatus = false
        val user = User(uid = "u1", displayName = "Nova", originalName = "Nova")
        val editingState = DashboardUiState(
            savedLayout = DashboardLayout.defaultLayout(),
            draftLayout = DashboardLayout.defaultLayout(),
            isEditing = true,
            statusMessage = "Added Personal Presence widget."
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF,
                layoutDensity = LayoutDensity.COMPACT,
                motionLevel = MotionLevel.REDUCED
            ) {
                DashboardContent(
                    user = user,
                    recentPosts = listOf(
                        Post(id = "p1", authorId = "u2", authorDisplayName = "Aria", content = "Signal check from orbit", likesCount = 4)
                    ),
                    unreadNotificationsCount = 2,
                    recentNotifications = emptyList(),
                    modulePreferencesState = ModulePreferencesState(),
                    uiState = editingState,
                    onNavigateToRoute = {},
                    onTogglePinModule = {},
                    onSelectPrimaryEntryPoint = {},
                    onRecordModuleOpened = {},
                    onEnterEditMode = { enteredEdit = true },
                    onCancelEditing = {},
                    onSaveEditing = { saved = true },
                    onShowAddWidgetSheet = {},
                    onAddWidget = {},
                    onRemoveWidget = {},
                    onToggleWidgetVisibility = {},
                    onMoveWidgetUp = {},
                    onMoveWidgetDown = {},
                    onOpenWidgetConfig = {},
                    onPromptRestoreDefault = {},
                    onRestoreDefault = {},
                    onClearStatusMessage = { dismissedStatus = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_edit_toolbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_save_button").performClick()
        assertTrue(saved)
        assertFalse(enteredEdit)
    }

    @Test
    fun dashboardContent_emptyStateAppearsWhenNoVisibleWidgetsRemain() {
        val user = User(uid = "u1", displayName = "Nova", originalName = "Nova")
        val emptyState = DashboardUiState(
            savedLayout = DashboardLayout(widgets = emptyList()),
            isLoadingLayout = false
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF,
                motionLevel = MotionLevel.OFF
            ) {
                DashboardContent(
                    user = user,
                    recentPosts = emptyList(),
                    unreadNotificationsCount = 0,
                    recentNotifications = emptyList(),
                    modulePreferencesState = ModulePreferencesState(),
                    uiState = emptyState,
                    onNavigateToRoute = {},
                    onTogglePinModule = {},
                    onSelectPrimaryEntryPoint = {},
                    onRecordModuleOpened = {},
                    onEnterEditMode = {},
                    onCancelEditing = {},
                    onSaveEditing = {},
                    onShowAddWidgetSheet = {},
                    onAddWidget = {},
                    onRemoveWidget = {},
                    onToggleWidgetVisibility = {},
                    onMoveWidgetUp = {},
                    onMoveWidgetDown = {},
                    onOpenWidgetConfig = {},
                    onPromptRestoreDefault = {},
                    onRestoreDefault = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("dashboard_empty_state").assertIsDisplayed()
    }

    @Test
    fun widgetConfigDialog_buffersChangesUntilApply() {
        var appliedSize: DashboardWidgetSize? = null
        var appliedConfig: DashboardWidgetConfig? = null
        var dismissed = false
        val instance = DashboardWidgetInstance(
            instanceId = "w_posts",
            type = DashboardWidgetType.LATEST_POSTS,
            order = 0,
            size = DashboardWidgetSize.STANDARD,
            config = DashboardWidgetConfig(itemLimit = 2, showSecondaryMetadata = true)
        )

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF
            ) {
                WidgetConfigDialog(
                    instance = instance,
                    onApply = { size, cfg ->
                        appliedSize = size
                        appliedConfig = cfg
                    },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("widget_config_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_size_compact").performClick()
        // Before clicking Apply, nothing is committed
        assertNull(appliedSize)

        composeTestRule.onNodeWithTag("widget_config_apply").performClick()
        assertEquals(DashboardWidgetSize.COMPACT, appliedSize)
        assertNotNull(appliedConfig)
        assertTrue(dismissed)
    }

    @Test
    fun worldContent_rendersDiscoverySectionsAndPreservesAnomalyGlyph() {
        var openedRoute: String? = null
        val commRepo = LocalCommunityRepository()
        val worldVm = WorldViewModel("u1", commRepo)

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.SKY,
                horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF,
                layoutDensity = LayoutDensity.SPACIOUS
            ) {
                WorldContent(
                    modulePreferencesState = ModulePreferencesState(
                        selectedInterests = setOf("Community")
                    ),
                    uiState = worldVm.uiState.value,
                    recentPosts = emptyList(),
                    onNavigateToRoute = { openedRoute = it },
                    onTogglePinModule = {},
                    onRecordModuleOpened = {},
                    onToggleInterest = {},
                    onTogglePersonalizeDiscovery = {},
                    onSearchQueryChange = {},
                    onSelectCategory = {},
                    onToggleOnlyAvailable = {},
                    onSetShowInterestsDialog = {},
                    onToggleJoinCommunity = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("world_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("zenith_anomaly_glyph").assertIsDisplayed()
        composeTestRule.onNodeWithTag("world_recommended_section").assertIsDisplayed()
        // Recent echoes must NOT appear when recentPosts is empty (no fabricated posts)
        composeTestRule.onNodeWithTag("world_recent_echoes_section").assertDoesNotExist()

        composeTestRule.onNodeWithTag("world_lazy_column")
            .performScrollToNode(hasTestTag("world_communities_section"))
        composeTestRule.onNodeWithTag("world_communities_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("world_all_communities_button").performScrollTo().performClick()
        assertEquals("communities", openedRoute)
    }

    @Test
    fun worldContent_emptyFilterStateProvidesClearFiltersAction() {
        var cleared = false

        composeTestRule.setContent {
            VoidTheme(
                visualTheme = VisualTheme.NIGHT_FOREST,
                horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF
            ) {
                WorldContent(
                    modulePreferencesState = ModulePreferencesState(),
                    uiState = WorldUiState(
                        searchQuery = "zzznonexistentmodule",
                        statusMessage = "Joined Sanctuary."
                    ),
                    recentPosts = emptyList(),
                    onNavigateToRoute = {},
                    onTogglePinModule = {},
                    onRecordModuleOpened = {},
                    onToggleInterest = {},
                    onTogglePersonalizeDiscovery = {},
                    onSearchQueryChange = {},
                    onSelectCategory = {},
                    onToggleOnlyAvailable = {},
                    onSetShowInterestsDialog = {},
                    onToggleJoinCommunity = {},
                    onClearFilters = { cleared = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("world_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("world_lazy_column")
            .performScrollToNode(hasTestTag("world_empty_state"))
        composeTestRule.onNodeWithTag("world_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("world_clear_filters_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(cleared)
    }

    @Test
    fun moduleDetailDialog_distinguishesAvailableAndComingSoonWithStickyActions() {
        var openedModuleId: String? = null
        composeTestRule.setContent {
            VoidTheme(visualTheme = VisualTheme.NIGHT_FOREST, horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF) {
                ModuleDetailDialog(
                    module = VoidModuleRegistry.COMMUNITIES,
                    isPinned = false,
                    onTogglePin = {},
                    onOpenModule = { openedModuleId = it.id },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("module_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("ACTIVE SECTOR").assertIsDisplayed()
        // Sticky bottom action bar: reachable directly without scrolling
        composeTestRule.onNodeWithTag("toggle_pin_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_module_button").assertIsDisplayed().performClick()
        assertEquals("communities", openedModuleId)
    }

    @Test
    fun moduleDetailDialog_comingSoonShowsStatusReasonAndStickyReturn() {
        var dismissed = false
        composeTestRule.setContent {
            VoidTheme(visualTheme = VisualTheme.SKY, horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF) {
                ModuleDetailDialog(
                    module = VoidModuleRegistry.WEATHER,
                    isPinned = true,
                    onTogglePin = {},
                    onOpenModule = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("module_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("SECTOR IN DEVELOPMENT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_module_dialog").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("open_module_button").assertDoesNotExist()
        assertTrue(dismissed)
    }
}
