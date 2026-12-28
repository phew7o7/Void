package com.example

import com.example.core.ui.horror.HorrorEngine
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.anomaly.AnomalyManager
import com.example.core.ui.horror.anomaly.AnomalyRegistry
import com.example.core.ui.horror.discovery.DiscoveryRepository
import com.example.core.ui.horror.discovery.DiscoveryState
import com.example.core.ui.horror.discovery.LoreFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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
import org.junit.Test

class FakeDiscoveryRepository : DiscoveryRepository {
    private val discoveries = mutableListOf<com.example.core.ui.horror.discovery.Discovery>()
    private val flow = MutableStateFlow<List<com.example.core.ui.horror.discovery.Discovery>>(emptyList())

    override fun getDiscoveries(): Flow<List<com.example.core.ui.horror.discovery.Discovery>> = flow.asStateFlow()

    override suspend fun recordDiscovery(discoveryId: String, fragment: LoreFragment): Boolean {
        if (discoveries.any { it.id == discoveryId }) return false
        val d = com.example.core.ui.horror.discovery.Discovery(
            id = discoveryId,
            title = fragment.title,
            clueReference = fragment.nextClueReference ?: "Sector Archive",
            fragment = fragment,
            state = DiscoveryState.DISCOVERED,
            discoveredAt = System.currentTimeMillis()
        )
        discoveries.add(d)
        flow.value = discoveries.toList()
        return true
    }

    override suspend fun acknowledgeDiscovery(discoveryId: String) {
        val index = discoveries.indexOfFirst { it.id == discoveryId }
        if (index != -1) {
            discoveries[index] = discoveries[index].copy(state = DiscoveryState.ACKNOWLEDGED)
            flow.value = discoveries.toList()
        }
    }

    override suspend fun clearDiscoveries() {
        discoveries.clear()
        flow.value = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnomalyInteractionUnitTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun levelZero_producesNoAnomalyEvents() = testScope.runTest {
        val engine = HorrorEngine()
        assertEquals(HorrorLevel.NORMAL, engine.state.value.level)

        val repository = FakeDiscoveryRepository()
        val manager = AnomalyManager(engine, repository, this)

        // Evaluate screen enter trigger at Level 0
        val event = manager.processTrigger(HorrorTrigger.OnScreenEnter("world"))
        assertNull("Level 0 must NEVER produce an anomaly event", event)

        // Evaluate community open trigger at Level 0
        val commEvent = manager.processTrigger(HorrorTrigger.OnCommunityOpen("void-sentinels"))
        assertNull("Level 0 must NEVER trigger community ARG lore", commEvent)

        // Verify discoveries list remains completely empty
        val discoveries = repository.getDiscoveries().first()
        assertTrue(discoveries.isEmpty())
    }

    @Test
    fun minimumHorrorLevel_isStrictlyEnforced() = testScope.runTest {
        val engine = HorrorEngine()
        val repository = FakeDiscoveryRepository()
        val manager = AnomalyManager(engine, repository, this)

        // 1. Level 1 (SUBTLE): Night mist shift triggers, but Level 2+ echo star does NOT
        engine.updateLevel(HorrorLevel.SUBTLE)
        val nightEvent = manager.processTrigger(HorrorTrigger.RandomizedEnvironmental(1.0f, 10L))
        assertNotNull(nightEvent)
        assertEquals(AnomalyRegistry.ENV_SHIFT_NIGHT.id, nightEvent?.id)

        val echoAtLevel1 = manager.processTrigger(HorrorTrigger.OnScreenEnter("world"))
        assertNull("Echo star requires Level 2 (UNEASY), should not trigger at Level 1", echoAtLevel1)

        // 2. Level 2 (UNEASY): Echo star now triggers
        engine.updateLevel(HorrorLevel.UNEASY)
        val echoAtLevel2 = manager.processTrigger(HorrorTrigger.OnScreenEnter("world"))
        assertNotNull(echoAtLevel2)
        assertEquals(AnomalyRegistry.ECHO_HERO_STAR.id, echoAtLevel2?.id)

        // Community lore requires Level 3 (ANOMALOUS), should fail at Level 2
        val loreAtLevel2 = manager.processTrigger(HorrorTrigger.OnCommunityOpen("void-sentinels"))
        assertNull("Community lore requires Level 3, should not trigger at Level 2", loreAtLevel2)

        // 3. Level 3 (ANOMALOUS): Community lore triggers
        engine.updateLevel(HorrorLevel.ANOMALOUS)
        val loreAtLevel3 = manager.processTrigger(HorrorTrigger.OnCommunityOpen("void-sentinels"))
        assertNotNull(loreAtLevel3)
        assertEquals(AnomalyRegistry.LORE_GENESIS_QUIET.id, loreAtLevel3?.id)
    }

    @Test
    fun anomalyCooldown_preventsRepeatedTriggers() = testScope.runTest {
        val engine = HorrorEngine()
        engine.updateLevel(HorrorLevel.UNEASY)
        val repository = FakeDiscoveryRepository()
        val manager = AnomalyManager(engine, repository, this)

        val baseTime = 100_000L
        val firstTrigger = manager.processTrigger(HorrorTrigger.OnScreenEnter("world"), currentTimeMs = baseTime)
        assertNotNull("First trigger must succeed", firstTrigger)
        assertTrue(manager.isAnomalyOnCooldown(AnomalyRegistry.ECHO_HERO_STAR.id, currentTimeMs = baseTime + 1000L))

        // Immediate subsequent trigger within 60s cooldown fails
        val immediateSubsequent = manager.processTrigger(
            HorrorTrigger.OnScreenEnter("world"),
            currentTimeMs = baseTime + 10_000L
        )
        assertNull("Subsequent trigger within cooldown must return null", immediateSubsequent)

        // After cooldown expires (> 60,000ms), trigger succeeds again
        val afterCooldown = manager.processTrigger(
            HorrorTrigger.OnScreenEnter("world"),
            currentTimeMs = baseTime + 65_000L
        )
        assertNotNull("Trigger after cooldown must succeed", afterCooldown)
    }

    @Test
    fun discoveryRecordingAndDuplicatePrevention() = testScope.runTest {
        val engine = HorrorEngine()
        engine.updateLevel(HorrorLevel.ANOMALOUS)
        val repository = FakeDiscoveryRepository()
        val manager = AnomalyManager(engine, repository, this)

        // Trigger community lore
        manager.processTrigger(HorrorTrigger.OnCommunityOpen("void-sentinels"))
        testScheduler.advanceUntilIdle()

        val discoveries = repository.getDiscoveries().first()
        assertEquals(1, discoveries.size)
        val d = discoveries.first()
        assertEquals("disc_genesis_quiet", d.id)
        assertEquals(DiscoveryState.DISCOVERED, d.state)

        // Acknowledge discovery
        repository.acknowledgeDiscovery("disc_genesis_quiet")
        val ackDiscoveries = repository.getDiscoveries().first()
        assertEquals(DiscoveryState.ACKNOWLEDGED, ackDiscoveries.first().state)

        // Re-recording the exact same discovery ID returns false and prevents duplicate
        val reRecord = repository.recordDiscovery("disc_genesis_quiet", d.fragment)
        assertFalse("Duplicate discovery recording must be rejected", reRecord)
        assertEquals(1, repository.getDiscoveries().first().size)
    }

    @Test
    fun recursiveClueChain_continuity() = testScope.runTest {
        val engine = HorrorEngine()
        engine.updateLevel(HorrorLevel.ANOMALOUS)
        val repository = FakeDiscoveryRepository()
        val manager = AnomalyManager(engine, repository, this)

        // Step 1: Genesis quiet discovered at void-sentinels
        manager.processTrigger(HorrorTrigger.OnCommunityOpen("void-sentinels"))
        testScheduler.advanceUntilIdle()

        val step1 = repository.getDiscoveries().first().first()
        assertEquals("c/astral-cartography", step1.fragment.nextClueReference)

        // Step 2: Navigate to astral-cartography per step 1 clue
        manager.processTrigger(HorrorTrigger.OnCommunityOpen("astral-cartography"))
        testScheduler.advanceUntilIdle()

        val allDiscoveries = repository.getDiscoveries().first()
        assertEquals(2, allDiscoveries.size)

        val step2 = allDiscoveries.firstOrNull { it.id == "disc_remembering_rift" }
        assertNotNull(step2)
        assertEquals(2, step2?.fragment?.orderInChain)
        assertEquals("c/order-of-eclipse", step2?.fragment?.nextClueReference)
    }

    @Test
    fun disablingHorror_stopsActiveTriggersWhilePreservingDiscoveries() = testScope.runTest {
        val engine = HorrorEngine()
        engine.updateLevel(HorrorLevel.ANOMALOUS)
        val repository = FakeDiscoveryRepository()
        val manager = AnomalyManager(engine, repository, this)

        // Discover a fragment at Level 3
        manager.processTrigger(HorrorTrigger.OnCommunityOpen("void-sentinels"))
        testScheduler.advanceUntilIdle()
        assertEquals(1, repository.getDiscoveries().first().size)

        // User sets Horror Level to 0 (NORMAL)
        engine.updateLevel(HorrorLevel.NORMAL)

        // Subsequent triggers must now immediately fail
        val postDisableTrigger = manager.processTrigger(HorrorTrigger.OnCommunityOpen("astral-cartography"))
        assertNull("Triggers must immediately halt when Horror Level is 0", postDisableTrigger)

        // Previously discovered lore is safely preserved
        val preservedDiscoveries = repository.getDiscoveries().first()
        assertEquals("Previously discovered lore must not be wiped when disabling horror", 1, preservedDiscoveries.size)
    }
}
