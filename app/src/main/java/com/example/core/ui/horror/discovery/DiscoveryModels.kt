package com.example.core.ui.horror.discovery

import androidx.compose.runtime.Immutable

/**
 * State of an ARG discovery.
 */
enum class DiscoveryState {
    UNDISCOVERED,
    DISCOVERED,
    ACKNOWLEDGED,
    COMPLETED
}

/**
 * Atomic piece of VOID lore or reality-layer telemetry.
 */
@Immutable
data class LoreFragment(
    val id: String,
    val title: String,
    val textSnippet: String,
    val sectorOrigin: String,
    val orderInChain: Int = 1,
    val nextClueReference: String? = null
)

/**
 * An interconnected chain of ARG clues.
 */
@Immutable
data class ClueChain(
    val id: String,
    val title: String,
    val description: String,
    val fragments: List<LoreFragment> = emptyList()
)

/**
 * A user's recorded discovery instance.
 */
@Immutable
data class Discovery(
    val id: String,
    val title: String,
    val clueReference: String,
    val fragment: LoreFragment,
    val state: DiscoveryState = DiscoveryState.DISCOVERED,
    val discoveredAt: Long = System.currentTimeMillis()
)
