package com.example

import android.content.Context
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.horror.HorrorEngine
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModuleRegistry
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.theme.VoidTheme
import com.example.data.repository.AuthRepository
import com.example.data.repository.PostRepository
import com.example.data.repository.SocialRepository
import com.example.data.settings.ModulePreferencesState
import com.example.domain.model.AuthState
import com.example.domain.model.Comment
import com.example.domain.model.Post
import com.example.domain.model.PostSearchPage
import com.example.domain.model.PublicProfile
import com.example.domain.model.PublicProfileSearchPage
import com.example.domain.model.SocialGraphPage
import com.example.domain.model.User
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityType
import com.example.feature.community.repository.LocalCommunityRepository
import com.example.feature.search.LocalSearchHistoryRepository
import com.example.feature.search.SearchCategory
import com.example.feature.search.SearchContent
import com.example.feature.search.SearchFilterEngine
import com.example.feature.search.SearchUiState
import com.example.feature.search.SearchViewModel
import com.example.feature.search.SectionSearchState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class UnifiedSearchUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("void_search_history", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------
    // 1. RELEVANCE RANKING, MULTI-TOKEN MATCHING & PRIVACY
    // -------------------------------------------------------------

    @Test
    fun rankAndFilterPeople_prefersExactAndPrefixMatchesAndSupportsMultiToken() {
        val profiles = listOf(
            PublicProfile("u3", "Elena Nova Vance", "elena nova vance", followersCount = 99),
            PublicProfile("u2", "Nova Eclipse", "nova eclipse", followersCount = 10, handle = "nova_e"),
            PublicProfile("u1", "Nova", "nova", followersCount = 2),
            PublicProfile("u4", "Solis Relay", "solis relay", followersCount = 50, bio = "Observing Nova arrays")
        )

        val singleToken = SearchFilterEngine.rankAndFilterPeople("Nova", profiles)
        // Exact "Nova" -> prefix "Nova Eclipse" -> name token "Elena Nova Vance" -> bio match "Solis Relay"
        assertEquals(listOf("u1", "u2", "u3", "u4"), singleToken.map { it.uid })

        val multiToken = SearchFilterEngine.rankAndFilterPeople("  nova   vance ", profiles)
        assertEquals(listOf("u3"), multiToken.map { it.uid })
    }

    @Test
    fun rankAndFilterPosts_ranksStrongMatchesFirstWhileRetainingOlderMatches() {
        val posts = listOf(
            Post(id = "older_exact", authorId = "u1", authorDisplayName = "Kael", content = "signal beacon calibration complete", createdAt = 100L),
            Post(id = "newer_partial", authorId = "u2", authorDisplayName = "Mira", content = "checking the beacon before low signal fades", createdAt = 5000L),
            Post(id = "middle_author", authorId = "u3", authorDisplayName = "Beacon", content = "signal log", createdAt = 2000L)
        )

        val ranked = SearchFilterEngine.rankAndFilterPosts("signal beacon", posts)
        // Exact phrase "signal beacon" in older_exact outranks scattered tokens in newer_partial, and all 3 are preserved
        assertEquals(3, ranked.size)
        assertEquals("older_exact", ranked.first().id)
        assertTrue(ranked.any { it.id == "newer_partial" })
        assertTrue(ranked.any { it.id == "middle_author" })
    }

    @Test
    fun filterModules_matchesNameCapabilitiesTagsAndRespectsStateFilter() {
        val vesselMatches = SearchFilterEngine.filterModules(query = "3d vessel", stateFilter = null)
        assertEquals(VoidModuleRegistry.CHARACTER_STUDIO.id, vesselMatches.first().id)

        // Matches via module capability ("watchlists" is in MOVIES capabilities)
        val capabilityMatches = SearchFilterEngine.filterModules(query = "watchlists", stateFilter = null)
        assertTrue(capabilityMatches.any { it.id == VoidModuleRegistry.MOVIES.id })

        val moviesAvailable = SearchFilterEngine.filterModules(
            query = "movies",
            stateFilter = ModuleState.AVAILABLE
        )
        assertTrue(moviesAvailable.isEmpty())
    }

    @Test
    fun filterCommunities_hidesPrivateDescriptionUnlessMemberAndRanksExactFirst() {
        val secretPhrase = "classified cipher archive vault"
        val communities = listOf(
            Community(
                id = "pub-1",
                name = "Signal Cartographers",
                handle = "c/cartographers",
                tagline = "Public relay nodes",
                description = "Open forum for route mapping",
                type = CommunityType.PUBLIC_COMMUNITY,
                isMember = false
            ),
            Community(
                id = "priv-1",
                name = "Order of Eclipse",
                handle = "c/eclipse",
                tagline = "Restricted research collective",
                description = secretPhrase,
                type = CommunityType.PRIVATE_GROUP,
                isMember = false
            ),
            Community(
                id = "pub-2",
                name = "Eclipse",
                handle = "c/eclipse-open",
                tagline = "Solar alignment watchers",
                description = "Open circle",
                type = CommunityType.PUBLIC_COMMUNITY,
                isMember = false
            )
        )

        // Secret phrase in private group description is blocked when non-member
        val blockedMatch = SearchFilterEngine.rankAndFilterCommunities("classified cipher", communities)
        assertTrue(blockedMatch.isEmpty())

        // Exact name match "Eclipse" ranks ahead of "Order of Eclipse"
        val publicMetaMatch = SearchFilterEngine.rankAndFilterCommunities("Eclipse", communities)
        assertEquals(listOf("pub-2", "priv-1"), publicMetaMatch.map { it.id })

        // Once user joins, private description becomes searchable
        val joinedCommunities = communities.map {
            if (it.id == "priv-1") it.copy(isMember = true) else it
        }
        val memberMatch = SearchFilterEngine.rankAndFilterCommunities("classified cipher", joinedCommunities)
        assertEquals(listOf("priv-1"), memberMatch.map { it.id })
    }

    @Test
    fun publicProfileFromMap_ignoresSensitivePrivateFieldsIfUnexpectedlyPresent() {
        val parsed = PublicProfile.fromMap(
            uid = "u_priv",
            map = mapOf(
                "displayName" to "Astra",
                "displayNameLowercase" to "astra",
                "followersCount" to 7L,
                "followingCount" to 3L,
                "handle" to "astra_v",
                "bio" to "Starlight observer",
                "email" to "secret@example.com",
                "originalName" to "Secret Legal Name"
            )
        )
        assertEquals("u_priv", parsed.uid)
        assertEquals("Astra", parsed.displayName)
        assertEquals("astra_v", parsed.handle)
        assertEquals("Starlight observer", parsed.bio)
        assertFalse(parsed.toMap().containsKey("email"))
        assertFalse(parsed.toMap().containsKey("originalName"))
    }

    // -------------------------------------------------------------
    // 2. SEARCH HISTORY ISOLATION, ORDERING, CONFIRMATION & PAUSE
    // -------------------------------------------------------------

    @Test
    fun localSearchHistory_isolatesUsersNormalizesWhitespaceReordersDuplicatesAndConfirmsClear() = runTest(testDispatcher) {
        val repo = LocalSearchHistoryRepository(context)
        val userA = "user_alpha"
        val userB = "user_beta"

        repo.recordQuery(userB, "BetaOnlyQuery")

        repo.recordQuery(userA, "a") // Too short -> ignored
        repo.recordQuery(userA, "  Astral   Relay ")
        repo.recordQuery(userA, "Eclipse")
        repo.recordQuery(userA, "astral relay") // Normalizes + moves to top

        val vm = SearchViewModel(
            socialRepository = FakeSearchSocialRepository(),
            postRepository = FakeSearchPostRepository(),
            communityRepository = LocalCommunityRepository(),
            authRepository = FakeSearchAuthRepository(userA),
            searchHistoryRepository = repo,
            debounceMs = 300L
        )
        advanceUntilIdle()

        // Ordered most-recent first, isolated from userB
        assertEquals(listOf("astral relay", "Eclipse"), vm.uiState.value.recentQueries)
        assertEquals(listOf("BetaOnlyQuery"), repo.observeHistory(userB).first().queries)

        // Clear-all confirmation flow
        vm.requestClearSearchHistory()
        assertTrue(vm.uiState.value.showClearHistoryConfirmation)
        vm.dismissClearSearchHistory()
        assertFalse(vm.uiState.value.showClearHistoryConfirmation)
        assertEquals(2, vm.uiState.value.recentQueries.size)

        vm.requestClearSearchHistory()
        vm.confirmClearSearchHistory()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.showClearHistoryConfirmation)
        assertTrue(vm.uiState.value.recentQueries.isEmpty())

        // User B's history unaffected
        assertEquals(listOf("BetaOnlyQuery"), repo.observeHistory(userB).first().queries)

        // Pause prevents saving; resume allows again
        vm.setSaveHistoryEnabled(false)
        vm.onQueryChange("Quantum")
        vm.submitSearch()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.saveHistoryEnabled)
        assertTrue(vm.uiState.value.recentQueries.isEmpty())

        vm.setSaveHistoryEnabled(true)
        vm.onQueryChange("Signal")
        vm.submitSearch()
        advanceUntilIdle()
        assertEquals(listOf("Signal"), vm.uiState.value.recentQueries)

        vm.removeRecentQuery("signal")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.recentQueries.isEmpty())
    }

    // -------------------------------------------------------------
    // 3. VIEWMODEL DEBOUNCE, LAZY SECTION SWITCH, DUPLICATE PAGINATION GUARD
    // -------------------------------------------------------------

    @Test
    fun viewModel_debouncesRapidTypingAndCancelsStaleSearch() = runTest(testDispatcher) {
        val fakeSocial = FakeSearchSocialRepository(
            people = listOf(
                PublicProfile("u1", "Nova", "nova", followersCount = 12),
                PublicProfile("u2", "Nebula", "nebula", followersCount = 4)
            )
        )
        val fakePosts = FakeSearchPostRepository(
            posts = listOf(
                Post(id = "p1", authorId = "u1", authorDisplayName = "Nova", content = "Nebula sector telemetry", createdAt = 1000L)
            )
        )
        val vm = SearchViewModel(
            socialRepository = fakeSocial,
            postRepository = fakePosts,
            communityRepository = LocalCommunityRepository(),
            authRepository = FakeSearchAuthRepository("me"),
            searchHistoryRepository = LocalSearchHistoryRepository(context),
            debounceMs = 350L
        )
        advanceUntilIdle()

        vm.onQueryChange("No")
        advanceTimeBy(150L)
        assertEquals(0, fakeSocial.searchCalls.size)

        vm.onQueryChange("Neb")
        advanceTimeBy(400L)
        advanceUntilIdle()

        assertEquals(listOf("Neb"), fakeSocial.searchCalls)
        assertEquals(listOf("Nebula"), vm.uiState.value.people.items.map { it.displayName })
        assertEquals(listOf("p1"), vm.uiState.value.posts.items.map { it.id })
    }

    @Test
    fun viewModel_preventsDuplicatePaginationAndPreservesSearchedSectionsAcrossCategorySwitches() = runTest(testDispatcher) {
        val manyPeople = (1..20).map { i ->
            PublicProfile(
                uid = "user_$i",
                displayName = "Voyager ${i.toString().padStart(2, '0')}",
                displayNameLowercase = "voyager ${i.toString().padStart(2, '0')}",
                followersCount = i.toLong()
            )
        }
        val manyPosts = (1..35).map { i ->
            Post(
                id = "post_$i",
                authorId = "user_$i",
                authorDisplayName = "Voyager $i",
                content = "beacon signal #$i",
                createdAt = (1000 - i).toLong()
            )
        }
        val fakeSocial = FakeSearchSocialRepository(people = manyPeople, artificialDelayMs = 200L)
        val fakePosts = FakeSearchPostRepository(posts = manyPosts, artificialDelayMs = 200L)

        val vm = SearchViewModel(
            socialRepository = fakeSocial,
            postRepository = fakePosts,
            communityRepository = LocalCommunityRepository(),
            authRepository = FakeSearchAuthRepository("me"),
            searchHistoryRepository = null,
            debounceMs = 0L
        )
        advanceUntilIdle()

        // Search inside POSTS first -> People hasn't been searched yet
        vm.selectCategory(SearchCategory.POSTS)
        vm.onQueryChange("Voyager")
        vm.submitSearch()
        advanceUntilIdle()

        assertEquals(0, fakeSocial.searchCalls.size)
        assertEquals(1, fakePosts.searchCalls.size)
        assertFalse(vm.uiState.value.people.hasSearched)
        assertTrue(vm.uiState.value.posts.hasSearched)

        // Switching to ALL preserves already-fetched POSTS without re-calling postRepository, and fetches missing PEOPLE
        vm.selectCategory(SearchCategory.ALL)
        assertEquals("Voyager", vm.uiState.value.query)
        advanceUntilIdle()
        assertEquals(1, fakeSocial.searchCalls.size)
        assertEquals(1, fakePosts.searchCalls.size)

        // Duplicate rapid loadMorePeople calls only trigger ONE page fetch
        vm.selectCategory(SearchCategory.PEOPLE)
        vm.loadMorePeople()
        vm.loadMorePeople()
        advanceTimeBy(50L)
        assertEquals(2, fakeSocial.searchCalls.size)
        advanceUntilIdle()
        assertEquals(20, vm.uiState.value.people.items.size)
        assertFalse(vm.uiState.value.people.hasMore)

        // Same duplicate protection for loadMorePosts
        vm.selectCategory(SearchCategory.POSTS)
        vm.loadMorePosts()
        vm.loadMorePosts()
        advanceTimeBy(50L)
        assertEquals(2, fakePosts.searchCalls.size)
        advanceUntilIdle()
        assertEquals(35, vm.uiState.value.posts.scannedCount)
        assertFalse(vm.uiState.value.posts.hasMore)
    }

    @Test
    fun viewModel_dropsStaleResponsesWhenQueryClearedMidFlight() = runTest(testDispatcher) {
        val fakeSocial = FakeSearchSocialRepository(
            people = listOf(PublicProfile("u1", "Nova", "nova")),
            artificialDelayMs = 500L
        )
        val vm = SearchViewModel(
            socialRepository = fakeSocial,
            postRepository = FakeSearchPostRepository(),
            communityRepository = LocalCommunityRepository(),
            authRepository = FakeSearchAuthRepository("me"),
            searchHistoryRepository = null,
            debounceMs = 0L
        )
        advanceUntilIdle()

        vm.onQueryChange("Nova")
        vm.submitSearch()
        advanceTimeBy(100L)
        vm.clearQuery()
        advanceUntilIdle()

        assertEquals("", vm.uiState.value.query)
        assertFalse(vm.uiState.value.hasSearched)
        assertTrue(vm.uiState.value.people.items.isEmpty())
    }

    @Test
    fun viewModel_handlesSectionErrorIsolationAndRetry() = runTest(testDispatcher) {
        val fakeSocial = FakeSearchSocialRepository(
            people = listOf(PublicProfile("u1", "Astra", "astra")),
            shouldFailSearch = true
        )
        val fakePosts = FakeSearchPostRepository(
            posts = listOf(Post(id = "p1", authorId = "u1", authorDisplayName = "Astra", content = "Astra telemetry", createdAt = 100L))
        )

        val vm = SearchViewModel(
            socialRepository = fakeSocial,
            postRepository = fakePosts,
            communityRepository = LocalCommunityRepository(),
            authRepository = FakeSearchAuthRepository("me"),
            searchHistoryRepository = null,
            debounceMs = 0L
        )
        advanceUntilIdle()

        vm.onQueryChange("Astra")
        vm.submitSearch()
        advanceUntilIdle()

        assertEquals("Network failure", vm.uiState.value.people.errorMessage)
        assertEquals(1, vm.uiState.value.posts.items.size)

        fakeSocial.shouldFailSearch = false
        vm.retryPeople()
        advanceUntilIdle()

        assertNull(vm.uiState.value.people.errorMessage)
        assertEquals(listOf("Astra"), vm.uiState.value.people.items.map { it.displayName })
    }

    @Test
    fun horrorEngine_searchDoesNotIntroduceLevel0Anomalies() {
        val engine = HorrorEngine()
        assertEquals(HorrorLevel.NORMAL, engine.state.value.level)
        assertTrue(engine.evaluateTrigger(HorrorTrigger.OnScreenEnter("search")).isEmpty())
    }

    // -------------------------------------------------------------
    // 4. COMPOSE UI TESTS: DISCOVERY, PERSONALIZATION OPT-OUT, CLEAR CONFIRMATION, RESULTS & THEMES
    // -------------------------------------------------------------

    @Test
    fun searchContent_personalizationOptOutAndClearHistoryDialogWorkInSkyReducedMotion() {
        var selectedRecent: String? = null
        var confirmedClear = false
        var toggledPersonalize: Boolean? = null

        val state = SearchUiState(
            query = "",
            selectedCategory = SearchCategory.ALL,
            allKnownCommunities = listOf(
                Community(
                    id = "pub-1",
                    name = "Signal Sentinels",
                    handle = "c/sentinels",
                    tagline = "Open perimeter watch",
                    description = "Public watch",
                    type = CommunityType.PUBLIC_COMMUNITY
                ),
                Community(
                    id = "priv-1",
                    name = "Order of Eclipse",
                    handle = "c/eclipse",
                    tagline = "Invitation research enclave",
                    description = "SECRET INTERNAL TEXT SHOULD NOT APPEAR",
                    type = CommunityType.PRIVATE_GROUP,
                    isMember = false
                )
            ),
            recentQueries = listOf("Astra", "Cartography"),
            showClearHistoryConfirmation = true,
            suggestedProfiles = listOf(
                PublicProfile("u1", "Solis", "solis", followersCount = 18, handle = "solis_node", bio = "Relay custodian")
            )
        )

        composeTestRule.setContent {
            VoidTheme(visualTheme = VisualTheme.SKY, motionLevel = MotionLevel.OFF) {
                SearchContent(
                    uiState = state,
                    modulePreferencesState = ModulePreferencesState(personalizeDiscovery = false),
                    recentFeedPosts = listOf(
                        Post(id = "p1", authorId = "u1", authorDisplayName = "Solis", content = "Daylight sky relay online", createdAt = 1000L)
                    ),
                    onQueryChange = {},
                    onSubmitSearch = {},
                    onClearQuery = {},
                    onSelectCategory = {},
                    onSelectRecentQuery = { selectedRecent = it },
                    onRemoveRecentQuery = {},
                    onClearHistory = { confirmedClear = true },
                    onToggleSaveHistory = {},
                    onToggleAvailableModulesOnly = {},
                    onTogglePersonalizeDiscovery = { toggledPersonalize = it },
                    onPersonClick = {},
                    onPostClick = {},
                    onCommunityClick = {},
                    onToggleJoinCommunity = {},
                    onOpenAvailableModule = {},
                    onTogglePinModule = {},
                    onLoadMorePeople = {},
                    onLoadMorePosts = {},
                    onRetryPeople = {},
                    onRetryPosts = {},
                    onRetrySuggestions = {},
                    onClearStatusMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        // Clear-history confirmation dialog is displayed & confirm button is >= 48dp
        composeTestRule.onNodeWithTag("search_clear_history_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_clear_history_confirm")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(confirmedClear)

        // Personalization opt-out label is honest and switch triggers callback
        composeTestRule.onNodeWithText("Standard Discovery").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_personalize_toggle").performClick()
        assertEquals(true, toggledPersonalize)

        // Recent query chip is >= 48dp
        composeTestRule.onNodeWithTag("search_recent_chip_0")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("Astra", selectedRecent)

        // Private community internal description never exposed to non-members
        composeTestRule.onNodeWithTag("search_discovery_home")
            .performScrollToNode(hasTestTag("search_community_priv-1"))
        composeTestRule.onNodeWithTag("search_community_priv-1").assertIsDisplayed()
        composeTestRule.onNodeWithText("SECRET INTERNAL TEXT SHOULD NOT APPEAR", substring = true)
            .assertDoesNotExist()
    }

    @Test
    fun searchContent_allResultsSectionNavigationCountsAndUnavailableModuleDialog() {
        var retriedPeople = false
        var openedModuleId: String? = null
        var switchedCategory: SearchCategory? = null

        val state = SearchUiState(
            query = "movies",
            selectedCategory = SearchCategory.ALL,
            people = SectionSearchState(
                items = emptyList(),
                errorMessage = "Timed out loading voyagers",
                hasSearched = true
            ),
            posts = SectionSearchState(
                items = listOf(
                    Post(id = "p_m1", authorId = "u9", authorDisplayName = "Mira", content = "Night screening movies list", createdAt = 5000L, likesCount = 3)
                ),
                hasSearched = true,
                scannedCount = 12
            ),
            modules = listOf(VoidModuleRegistry.MOVIES, VoidModuleRegistry.COMMUNITIES),
            hasSearched = true
        )

        composeTestRule.setContent {
            VoidTheme(visualTheme = VisualTheme.NIGHT_FOREST, horrorLevel = com.example.core.ui.theme.HorrorLevel.OFF) {
                SearchContent(
                    uiState = state,
                    modulePreferencesState = ModulePreferencesState(),
                    onQueryChange = {},
                    onSubmitSearch = {},
                    onClearQuery = {},
                    onSelectCategory = { switchedCategory = it },
                    onSelectRecentQuery = {},
                    onRemoveRecentQuery = {},
                    onClearHistory = {},
                    onToggleSaveHistory = {},
                    onToggleAvailableModulesOnly = {},
                    onTogglePersonalizeDiscovery = {},
                    onPersonClick = {},
                    onPostClick = {},
                    onCommunityClick = {},
                    onToggleJoinCommunity = {},
                    onOpenAvailableModule = { openedModuleId = it.id },
                    onTogglePinModule = {},
                    onLoadMorePeople = {},
                    onLoadMorePosts = {},
                    onRetryPeople = { retriedPeople = true },
                    onRetryPosts = {},
                    onRetrySuggestions = {},
                    onClearStatusMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()

        // Accurate Posts scanned count subtitle in ALL mode & section navigation
        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_see_all_posts"))
        composeTestRule.onNodeWithText("1 in 12 recent scanned").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_see_all_posts").performClick()
        assertEquals(SearchCategory.POSTS, switchedCategory)

        // Available module navigates immediately
        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_module_${VoidModuleRegistry.COMMUNITIES.id}"))
        composeTestRule.onNodeWithTag("search_module_${VoidModuleRegistry.COMMUNITIES.id}")
            .assertIsDisplayed()
            .performClick()
        assertEquals(VoidModuleRegistry.COMMUNITIES.id, openedModuleId)

        // Coming-soon module never launches directly; opens ModuleDetailDialog
        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_module_${VoidModuleRegistry.MOVIES.id}"))
        composeTestRule.onNodeWithTag("search_module_${VoidModuleRegistry.MOVIES.id}")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("module_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("module_detail_close_icon").performClick()
        composeTestRule.waitForIdle()

        // Scroll to people error card and trigger retry
        composeTestRule.onNodeWithTag("search_results_list")
            .performScrollToNode(hasTestTag("search_people_error_retry"))
        composeTestRule.onNodeWithTag("search_people_error_retry").performClick()
        assertTrue(retriedPeople)
    }

    @Test
    fun searchContent_emptyResultsStateShownWhenNothingMatchesAfterAllSectionsSearch() {
        val state = SearchUiState(
            query = "nonexistent_xyz",
            selectedCategory = SearchCategory.ALL,
            hasSearched = true,
            people = SectionSearchState(hasSearched = true),
            posts = SectionSearchState(hasSearched = true, scannedCount = 25),
            communities = emptyList(),
            modules = emptyList()
        )

        composeTestRule.setContent {
            VoidTheme {
                SearchContent(
                    uiState = state,
                    modulePreferencesState = ModulePreferencesState(),
                    onQueryChange = {},
                    onSubmitSearch = {},
                    onClearQuery = {},
                    onSelectCategory = {},
                    onSelectRecentQuery = {},
                    onRemoveRecentQuery = {},
                    onClearHistory = {},
                    onToggleSaveHistory = {},
                    onToggleAvailableModulesOnly = {},
                    onTogglePersonalizeDiscovery = {},
                    onPersonClick = {},
                    onPostClick = {},
                    onCommunityClick = {},
                    onToggleJoinCommunity = {},
                    onOpenAvailableModule = {},
                    onTogglePinModule = {},
                    onLoadMorePeople = {},
                    onLoadMorePosts = {},
                    onRetryPeople = {},
                    onRetryPosts = {},
                    onRetrySuggestions = {},
                    onClearStatusMessage = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_no_results").assertIsDisplayed()
    }
}

private class FakeSearchSocialRepository(
    private val people: List<PublicProfile> = emptyList(),
    var shouldFailSearch: Boolean = false,
    private val artificialDelayMs: Long = 0L
) : SocialRepository {
    val searchCalls = mutableListOf<String>()

    override suspend fun searchUsers(query: String, currentUserId: String?): Result<List<PublicProfile>> {
        if (artificialDelayMs > 0L) delay(artificialDelayMs)
        if (shouldFailSearch) return Result.failure(IllegalStateException("Network failure"))
        return Result.success(SearchFilterEngine.rankAndFilterPeople(query, people))
    }

    override suspend fun searchUsersPage(
        query: String,
        currentUserId: String?,
        pageSize: Int,
        cursorDisplayNameLowercase: String?
    ): Result<PublicProfileSearchPage> {
        searchCalls.add(query)
        if (artificialDelayMs > 0L) delay(artificialDelayMs)
        if (shouldFailSearch) return Result.failure(IllegalStateException("Network failure"))
        val prefix = SearchFilterEngine.tokenize(query).firstOrNull().orEmpty()
        val matchedPrefix = people
            .filter { it.displayNameLowercase.startsWith(prefix) }
            .sortedBy { it.displayNameLowercase }
        val afterCursor = if (cursorDisplayNameLowercase == null) {
            matchedPrefix
        } else {
            matchedPrefix.filter { it.displayNameLowercase > cursorDisplayNameLowercase }
        }
        val rawSlice = afterCursor.take(pageSize)
        return Result.success(
            PublicProfileSearchPage(
                users = SearchFilterEngine.rankAndFilterPeople(query, rawSlice),
                nextCursor = rawSlice.lastOrNull()?.displayNameLowercase,
                hasMore = afterCursor.size > pageSize
            )
        )
    }

    override suspend fun getSuggestedPublicProfiles(currentUserId: String?, limit: Int): Result<List<PublicProfile>> {
        return Result.success(people.filter { it.uid != currentUserId }.take(limit))
    }

    override suspend fun getPublicProfile(targetUserId: String, currentUserId: String?) =
        Result.failure<PublicProfile>(UnsupportedOperationException())

    override fun observeFollowState(currentUserId: String, targetUserId: String) = flowOf(false)
    override suspend fun followUser(currentUserId: String, targetUserId: String) = Result.success(Unit)
    override suspend fun unfollowUser(currentUserId: String, targetUserId: String) = Result.success(Unit)
    override suspend fun loadFollowersPage(targetUserId: String, currentUserId: String?, pageSize: Int, lastCreatedAt: Long?) =
        Result.success(SocialGraphPage(users = emptyList(), nextCursor = null, hasMore = false))
    override suspend fun loadFollowingPage(targetUserId: String, currentUserId: String?, pageSize: Int, lastCreatedAt: Long?) =
        Result.success(SocialGraphPage(users = emptyList(), nextCursor = null, hasMore = false))
}

private class FakeSearchPostRepository(
    private val posts: List<Post> = emptyList(),
    var shouldFail: Boolean = false,
    private val artificialDelayMs: Long = 0L
) : PostRepository {
    val searchCalls = mutableListOf<String>()

    override fun getPosts(currentUserId: String?) = flowOf(Result.success(posts))

    override suspend fun searchRecentPosts(
        query: String,
        currentUserId: String?,
        pageSize: Int,
        cursorCreatedAt: Long?
    ): Result<PostSearchPage> {
        searchCalls.add(query)
        if (artificialDelayMs > 0L) delay(artificialDelayMs)
        if (shouldFail) return Result.failure(IllegalStateException("Posts search error"))
        val ordered = posts.sortedByDescending { it.createdAt }
        val afterCursor = if (cursorCreatedAt == null) ordered else ordered.filter { it.createdAt < cursorCreatedAt }
        val window = afterCursor.take(pageSize)
        val matched = SearchFilterEngine.rankAndFilterPosts(query, window)
        return Result.success(
            PostSearchPage(
                posts = matched,
                scannedCount = window.size,
                nextCursorCreatedAt = window.lastOrNull()?.createdAt,
                hasMore = afterCursor.size > pageSize
            )
        )
    }

    override suspend fun createPost(authorId: String, authorDisplayName: String, content: String) =
        Result.failure<Post>(UnsupportedOperationException())
    override suspend fun likePost(postId: String, userId: String) = Result.success(Unit)
    override suspend fun unlikePost(postId: String, userId: String) = Result.success(Unit)
    override fun getComments(postId: String): Flow<Result<List<Comment>>> = flowOf(Result.success(emptyList()))
    override suspend fun createComment(postId: String, authorId: String, authorDisplayName: String, content: String, parentCommentId: String?) =
        Result.failure<Comment>(UnsupportedOperationException())
}

private class FakeSearchAuthRepository(private val uid: String) : AuthRepository {
    private val _authState = MutableStateFlow<AuthState>(
        AuthState.Authenticated(User(uid = uid, displayName = "Self", originalName = "Self", email = "test@void.local"))
    )
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()
    override suspend fun signInWithGoogle(context: Context) = Result.success(Unit)
    override suspend fun signInAnonymously() = Result.success(Unit)
    override suspend fun createProfile(displayName: String) =
        Result.success(User(uid = uid, displayName = displayName, originalName = displayName))
    override suspend fun signOut() {}
    override suspend fun checkUserProfile(uid: String, email: String) {}
    override fun updateCachedUser(user: User) {
        _authState.value = AuthState.Authenticated(user)
    }
}
