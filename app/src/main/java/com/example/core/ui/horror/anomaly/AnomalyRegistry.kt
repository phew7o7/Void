package com.example.core.ui.horror.anomaly

import com.example.core.ui.horror.HorrorEffect
import com.example.core.ui.horror.HorrorLevel
import com.example.core.ui.horror.HorrorTrigger
import com.example.core.ui.horror.discovery.LoreFragment

/**
 * Canonical registry of foundational VOID Anomaly Events.
 * Contains 8 carefully designed, safe, restrained anomalies spanning Levels 1 through 5.
 */
object AnomalyRegistry {

    val ENV_SHIFT_NIGHT = AnomalyEvent(
        id = "anomaly_env_shift_night",
        title = "Nocturnal Mist Fluctuation",
        minimumLevel = HorrorLevel.SUBTLE,
        rarity = 1.0f,
        cooldownMs = 45_000L,
        effect = HorrorEffect.EnvironmentalModifier(
            id = "eff_night_mist",
            minimumLevel = HorrorLevel.SUBTLE,
            mistDensityMultiplier = 1.25f,
            atmosphericShimmer = 0.04f
        ),
        triggerMatcher = { trigger ->
            trigger is HorrorTrigger.RandomizedEnvironmental ||
                    (trigger is HorrorTrigger.OnThemeChange && trigger.visualThemeName.equals("NIGHT_FOREST", ignoreCase = true))
        }
    )

    val ENV_SKY_LUMINESCENCE = AnomalyEvent(
        id = "anomaly_env_sky_luminescence",
        title = "Celestial Luminescence Drift",
        minimumLevel = HorrorLevel.SUBTLE,
        rarity = 1.0f,
        cooldownMs = 45_000L,
        effect = HorrorEffect.EnvironmentalModifier(
            id = "eff_sky_lumi",
            minimumLevel = HorrorLevel.SUBTLE,
            atmosphericShimmer = 0.06f,
            cloudDriftMultiplier = 1.2f
        ),
        triggerMatcher = { trigger ->
            trigger is HorrorTrigger.RandomizedEnvironmental ||
                    (trigger is HorrorTrigger.OnThemeChange && trigger.visualThemeName.equals("SKY", ignoreCase = true))
        }
    )

    val PHRASE_SYNC_INTERFERENCE = AnomalyEvent(
        id = "anomaly_phrase_sync",
        title = "Attunement Frequency Resonance",
        minimumLevel = HorrorLevel.UNEASY,
        rarity = 0.85f,
        cooldownMs = 30_000L,
        effect = HorrorEffect.TypographyModifier(
            id = "eff_phrase_sync",
            minimumLevel = HorrorLevel.UNEASY,
            contextKey = "SYNC",
            alternativePhrase = "Harmonizing sector coordinates...",
            glitchProbability = 0.0f
        ),
        triggerMatcher = { trigger -> trigger is HorrorTrigger.OnRefresh }
    )

    val ECHO_HERO_STAR = AnomalyEvent(
        id = "anomaly_echo_hero_star",
        title = "Zenith Resonance Echo",
        minimumLevel = HorrorLevel.UNEASY,
        rarity = 1.0f,
        cooldownMs = 60_000L,
        effect = HorrorEffect.EnvironmentalModifier(
            id = "eff_echo_star",
            minimumLevel = HorrorLevel.UNEASY,
            moonHueShift = 0.05f
        ),
        lorePayload = LoreFragment(
            id = "frag_echo_00",
            title = "Zenith Resonance // Echo",
            textSnippet = "A quiet harmonic pulse registered at the central coordinate. Something is listening.",
            sectorOrigin = "Sector 0 // Zenith"
        ),
        discoveryId = "disc_zenith_echo",
        triggerMatcher = { trigger -> trigger is HorrorTrigger.OnScreenEnter && trigger.route == "world" }
    )

    val LORE_GENESIS_QUIET = AnomalyEvent(
        id = "anomaly_lore_genesis",
        title = "Genesis Expanse Archive",
        minimumLevel = HorrorLevel.ANOMALOUS,
        rarity = 1.0f,
        cooldownMs = 60_000L,
        effect = HorrorEffect.LoreFragment(
            id = "eff_lore_genesis",
            minimumLevel = HorrorLevel.ANOMALOUS,
            title = "Genesis Expanse // The Quiet",
            textSnippet = "They constructed vessels to endure the stillness between stars. The first cycle never truly ended.",
            sectorOrigin = "c/void-sentinels"
        ),
        lorePayload = LoreFragment(
            id = "frag_genesis_01",
            title = "Genesis Expanse // The Quiet",
            textSnippet = "They constructed vessels to endure the stillness between stars. The first cycle never truly ended.",
            sectorOrigin = "c/void-sentinels",
            orderInChain = 1,
            nextClueReference = "c/astral-cartography"
        ),
        discoveryId = "disc_genesis_quiet",
        triggerMatcher = { trigger -> trigger is HorrorTrigger.OnCommunityOpen && trigger.communityId == "void-sentinels" }
    )

    val RECURSIVE_CLUE_RIFT = AnomalyEvent(
        id = "anomaly_recursive_rift",
        title = "Remembering Rift Coordinates",
        minimumLevel = HorrorLevel.ANOMALOUS,
        rarity = 1.0f,
        cooldownMs = 60_000L,
        effect = HorrorEffect.LoreFragment(
            id = "eff_recursive_rift",
            minimumLevel = HorrorLevel.ANOMALOUS,
            title = "Vector [34.92, -118.04] // The Remembering Rift",
            textSnippet = "Spatial nodes near Event Horizon recorded repeated materialization cycles. Access the Order of Eclipse.",
            sectorOrigin = "c/astral-cartography"
        ),
        lorePayload = LoreFragment(
            id = "frag_rift_02",
            title = "Vector [34.92, -118.04] // The Remembering Rift",
            textSnippet = "Spatial nodes near Event Horizon recorded repeated materialization cycles. Access the Order of Eclipse.",
            sectorOrigin = "c/astral-cartography",
            orderInChain = 2,
            nextClueReference = "c/order-of-eclipse"
        ),
        discoveryId = "disc_remembering_rift",
        triggerMatcher = { trigger -> trigger is HorrorTrigger.OnCommunityOpen && trigger.communityId == "astral-cartography" }
    )

    val CHAR_PHASE_AURA = AnomalyEvent(
        id = "anomaly_char_phase_aura",
        title = "3D Vessel Harmonic Shift",
        minimumLevel = HorrorLevel.DEEP,
        rarity = 1.0f,
        cooldownMs = 45_000L,
        effect = HorrorEffect.CharacterModifier(
            id = "eff_char_aura",
            minimumLevel = HorrorLevel.DEEP,
            eyeFlickerRate = 0.05f,
            auraDistortion = 0.40f
        ),
        triggerMatcher = { trigger -> trigger is HorrorTrigger.OnCharacterView }
    )

    val THRESHOLD_BREACH = AnomalyEvent(
        id = "anomaly_threshold_breach",
        title = "Terminal Expanse Singularity",
        minimumLevel = HorrorLevel.MAXIMUM,
        rarity = 1.0f,
        cooldownMs = 120_000L,
        effect = HorrorEffect.LoreFragment(
            id = "eff_threshold_breach",
            minimumLevel = HorrorLevel.MAXIMUM,
            title = "The Expanse Awakens // Terminal Node",
            textSnippet = "You were never an observer outside the glass. The vessel and the traveler are one.",
            sectorOrigin = "Singularity Core"
        ),
        lorePayload = LoreFragment(
            id = "frag_terminal_03",
            title = "The Expanse Awakens // Terminal Node",
            textSnippet = "You were never an observer outside the glass. The vessel and the traveler are one.",
            sectorOrigin = "Singularity Core",
            orderInChain = 3,
            nextClueReference = "Nexus Complete"
        ),
        discoveryId = "disc_terminal_breach",
        triggerMatcher = { trigger -> trigger is HorrorTrigger.LoreDiscovery && trigger.fragmentId == "breach_complete" }
    )

    val allEvents = listOf(
        ENV_SHIFT_NIGHT,
        ENV_SKY_LUMINESCENCE,
        PHRASE_SYNC_INTERFERENCE,
        ECHO_HERO_STAR,
        LORE_GENESIS_QUIET,
        RECURSIVE_CLUE_RIFT,
        CHAR_PHASE_AURA,
        THRESHOLD_BREACH
    )
}
