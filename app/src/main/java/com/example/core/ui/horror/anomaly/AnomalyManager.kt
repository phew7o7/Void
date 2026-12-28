package com.example.core.ui.horror.anomaly

import com.example.core.ui.horror.HorrorEngine
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.discovery.Discovery
import com.example.core.ui.horror.discovery.DiscoveryRepository
import com.example.core.ui.horror.discovery.DiscoveryState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Coordinates Anomaly Event triggering, cooldown enforcement, and ARG discovery recording.
 */
class AnomalyManager(
    private val horrorEngine: HorrorEngine,
    private val discoveryRepository: DiscoveryRepository,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main)
) {
    private val cooldownTimers = mutableMapOf<String, Long>()

    private val _latestDiscovery = MutableStateFlow<Discovery?>(null)
    val latestDiscovery: StateFlow<Discovery?> = _latestDiscovery.asStateFlow()

    /**
     * Evaluates a trigger and executes at most one matching anomaly event.
     * Enforces cooldowns, minimum levels, and safe boundaries.
     * Returns the triggered event or null.
     */
    fun processTrigger(
        trigger: HorrorTrigger,
        currentTimeMs: Long = System.currentTimeMillis(),
        fixedSeed: Long? = null
    ): AnomalyEvent? {
        val currentLevel = horrorEngine.state.value.level
        // Safe Boundary Guarantee: Level 0 never triggers any anomaly
        if (currentLevel == HorrorLevel.NORMAL) return null

        val candidateEvents = AnomalyRegistry.allEvents.filter { event ->
            event.enabled &&
                    currentLevel.isAtLeast(event.minimumLevel) &&
                    event.triggerMatcher(trigger) &&
                    (currentTimeMs - (cooldownTimers[event.id] ?: 0L)) >= event.cooldownMs
        }

        if (candidateEvents.isEmpty()) return null

        val selectedEvent = if (fixedSeed != null) {
            val rng = Random(fixedSeed)
            candidateEvents[rng.nextInt(candidateEvents.size)]
        } else {
            candidateEvents.first()
        }

        // Record cooldown
        cooldownTimers[selectedEvent.id] = currentTimeMs

        // If event carries an ARG lore payload, persist the discovery safely
        val payload = selectedEvent.lorePayload
        val discoveryId = selectedEvent.discoveryId
        if (payload != null && discoveryId != null) {
            scope.launch {
                val isNew = discoveryRepository.recordDiscovery(discoveryId, payload)
                if (isNew) {
                    _latestDiscovery.value = Discovery(
                        id = discoveryId,
                        title = payload.title,
                        clueReference = payload.nextClueReference ?: "Sector Archive",
                        fragment = payload,
                        state = DiscoveryState.DISCOVERED,
                        discoveredAt = currentTimeMs
                    )
                }
            }
        }

        return selectedEvent
    }

    fun dismissLatestDiscovery() {
        _latestDiscovery.value = null
    }

    fun isAnomalyOnCooldown(anomalyId: String, currentTimeMs: Long = System.currentTimeMillis()): Boolean {
        val lastTriggered = cooldownTimers[anomalyId] ?: return false
        val event = AnomalyRegistry.allEvents.firstOrNull { it.id == anomalyId } ?: return false
        return (currentTimeMs - lastTriggered) < event.cooldownMs
    }

    fun resetCooldowns() {
        cooldownTimers.clear()
    }
}
