package com.example.feature.world.discovery

import com.example.core.ui.module.ModuleCategory
import com.example.core.ui.module.ModuleState
import com.example.core.ui.module.VoidModule
import com.example.core.ui.module.VoidModuleRegistry
import com.example.data.settings.ModulePreferencesState
import com.example.feature.community.model.Community
import com.example.feature.community.model.CommunityMembershipStatus
import java.util.Locale

data class WorldDiscoveryRecommendations(
    val recommendedModules: List<VoidModule>,
    val recommendedCommunities: List<Community>,
    val basisLabel: String,
    val isPersonalized: Boolean
)

/**
 * Deterministic, transparent discovery ranking engine using only real user context
 * (selected interests, pinned modules, recently opened modules, and joined communities).
 * Never invents behavioral metrics or private tracking data.
 */
object WorldDiscoveryEngine {

    fun computeRecommendations(
        preferences: ModulePreferencesState,
        communities: List<Community>,
        allModules: List<VoidModule> = VoidModuleRegistry.allModules,
        maxModules: Int = 4,
        maxCommunities: Int = 3
    ): WorldDiscoveryRecommendations {
        val discoverableModules = allModules.filter {
            it.id != VoidModuleRegistry.WORLD.id &&
                !preferences.hiddenModuleIds.contains(it.id)
        }

        if (!preferences.personalizeDiscovery) {
            val standardModules = discoverableModules
                .sortedWith(
                    compareByDescending<VoidModule> { it.state == ModuleState.AVAILABLE }
                        .thenBy { preferences.pinnedModuleIds.contains(it.id) }
                        .thenBy { it.order }
                )
                .take(maxModules)

            val standardCommunities = communities
                .sortedByDescending { it.activeVoyagersCount }
                .take(maxCommunities)

            return WorldDiscoveryRecommendations(
                recommendedModules = standardModules,
                recommendedCommunities = standardCommunities,
                basisLabel = "Standard Ecosystem Spotlight (Personalization Off)",
                isPersonalized = false
            )
        }

        val normalizedInterests = preferences.selectedInterests
            .map { it.lowercase(Locale.ROOT) }
            .toSet()

        val recentCategories = preferences.recentModuleIds
            .mapNotNull { VoidModuleRegistry.findById(it)?.category }
            .toSet()

        val joinedCommunities = communities.filter {
            it.isMember || it.membershipStatus == CommunityMembershipStatus.JOINED
        }

        val scoredModules = discoverableModules.sortedWith(
            compareByDescending<VoidModule> { module ->
                scoreModule(
                    module = module,
                    preferences = preferences,
                    normalizedInterests = normalizedInterests,
                    recentCategories = recentCategories,
                    hasJoinedCommunities = joinedCommunities.isNotEmpty()
                )
            }.thenBy { it.order }
        ).take(maxModules)

        val scoredCommunities = communities.sortedWith(
            compareByDescending<Community> { community ->
                scoreCommunity(community, normalizedInterests)
            }.thenByDescending { it.activeVoyagersCount }
        ).take(maxCommunities)

        val basis = when {
            normalizedInterests.isNotEmpty() -> {
                "Personalized for: ${preferences.selectedInterests.sorted().joinToString(", ")}"
            }
            preferences.recentModuleIds.isNotEmpty() -> {
                "Based on your recent VOID sectors & active spaces"
            }
            else -> {
                "Curated from active VOID sectors"
            }
        }

        return WorldDiscoveryRecommendations(
            recommendedModules = scoredModules,
            recommendedCommunities = scoredCommunities,
            basisLabel = basis,
            isPersonalized = true
        )
    }

    private fun scoreModule(
        module: VoidModule,
        preferences: ModulePreferencesState,
        normalizedInterests: Set<String>,
        recentCategories: Set<ModuleCategory>,
        hasJoinedCommunities: Boolean
    ): Int {
        var score = 0

        // Prefer unpinned sectors for discovery so World expands horizons
        if (!preferences.pinnedModuleIds.contains(module.id)) {
            score += 30
        }

        // Strongly prioritize functional modules over coming-soon ones
        if (module.state == ModuleState.AVAILABLE) {
            score += 45
        } else if (module.state == ModuleState.REQUIRES_SETUP) {
            score += 20
        }

        // Explicit user interest tag matches
        val interestMatches = module.interestTags.count {
            normalizedInterests.contains(it.lowercase(Locale.ROOT))
        }
        score += interestMatches * 35

        // Recent category affinity
        if (recentCategories.contains(module.category)) {
            score += 15
        }

        // Gently boost Communities if user hasn't joined any yet
        if (module.id == VoidModuleRegistry.COMMUNITIES.id && !hasJoinedCommunities) {
            score += 18
        }

        return score
    }

    private fun scoreCommunity(
        community: Community,
        normalizedInterests: Set<String>
    ): Int {
        var score = 0
        val isJoined = community.isMember || community.membershipStatus == CommunityMembershipStatus.JOINED

        // Help users discover communities they are not yet part of
        if (!isJoined) {
            score += 40
        }

        if (normalizedInterests.isNotEmpty()) {
            val searchable = "${community.name} ${community.tagline} ${community.description}".lowercase(Locale.ROOT)
            if (normalizedInterests.any { interest ->
                    when (interest) {
                        "creativity" -> searchable.contains("craft") || searchable.contains("3d") || searchable.contains("forge") || searchable.contains("geometry")
                        "exploration" -> searchable.contains("map") || searchable.contains("cartography") || searchable.contains("rift") || searchable.contains("sector")
                        "community" -> searchable.contains("guardian") || searchable.contains("circle") || searchable.contains("enclave")
                        else -> searchable.contains(interest)
                    }
                }
            ) {
                score += 30
            }
        }

        score += (community.activeVoyagersCount.toInt().coerceAtMost(25))
        return score
    }
}
