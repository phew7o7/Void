package com.example.core.ui.horror

/**
 * Contextual categories for VOID UI text and messaging.
 */
enum class LanguageContext {
    NORMAL,
    LOADING,
    EMPTY,
    ERROR,
    SUCCESS,
    SYNC,
    NAVIGATION,
    PROFILE,
    MESSAGE,
    COMMUNITY,
    ANOMALY,
    LORE
}

/**
 * Centralized VOID Language System
 *
 * Provides context-sensitive wording modulated by active [HorrorLevel].
 *
 * Safe & Elegant Guidelines:
 * - At Level 0: Returns standard, familiar modern terminology.
 * - At Level 1: Extremely subtle, elegant phrasing shifts.
 * - At Levels 2-3: Noticeable but restrained spatial/resonance vocabulary.
 * - At Levels 4-5: Deeper reality matrix, event horizon, and anomaly language.
 *
 * Never outputs crass, spammy, or broken text.
 */
object VoidLanguageSystem {

    fun getPhrase(
        context: LanguageContext,
        horrorLevel: HorrorLevel,
        defaultFallback: String = ""
    ): String {
        return when (context) {
            LanguageContext.LOADING -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Loading..." }
                HorrorLevel.SUBTLE -> "Attuning frequencies..."
                HorrorLevel.UNEASY -> "Synchronizing sector..."
                HorrorLevel.ANOMALOUS -> "Resolving spatial harmonics..."
                HorrorLevel.DEEP -> "Reconstructing local matrix..."
                HorrorLevel.MAXIMUM -> "Interrogating the expanse..."
            }

            LanguageContext.EMPTY -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Nothing here yet." }
                HorrorLevel.SUBTLE -> "No echoes received."
                HorrorLevel.UNEASY -> "No signals detected in this sector."
                HorrorLevel.ANOMALOUS -> "The sector lies quiet."
                HorrorLevel.DEEP -> "Nothing remains here."
                HorrorLevel.MAXIMUM -> "The void has swallowed all transmissions."
            }

            LanguageContext.ERROR -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Something went wrong. Please try again." }
                HorrorLevel.SUBTLE -> "Signal temporarily interrupted."
                HorrorLevel.UNEASY -> "Frequency interference detected."
                HorrorLevel.ANOMALOUS -> "Dimensional boundary breach encountered."
                HorrorLevel.DEEP -> "Reality matrix desynchronized."
                HorrorLevel.MAXIMUM -> "The expanse rejected this query."
            }

            LanguageContext.SUCCESS -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Changes saved successfully." }
                HorrorLevel.SUBTLE -> "Synchronized."
                HorrorLevel.UNEASY -> "Vessel aligned."
                HorrorLevel.ANOMALOUS -> "Attunement bound."
                HorrorLevel.DEEP -> "Frequency permanently registered."
                HorrorLevel.MAXIMUM -> "Pattern etched into the expanse."
            }

            LanguageContext.SYNC -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Syncing..." }
                HorrorLevel.SUBTLE -> "Aligning signals..."
                HorrorLevel.UNEASY -> "Calibrating resonance..."
                HorrorLevel.ANOMALOUS -> "Harmonizing sector coordinates..."
                HorrorLevel.DEEP -> "Binding reality anchors..."
                HorrorLevel.MAXIMUM -> "Merging consciousness with the network..."
            }

            LanguageContext.NAVIGATION -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Explore" }
                HorrorLevel.SUBTLE -> "Traverse"
                HorrorLevel.UNEASY -> "Sector Transit"
                HorrorLevel.ANOMALOUS -> "Rift Navigation"
                HorrorLevel.DEEP -> "Dimensional Passage"
                HorrorLevel.MAXIMUM -> "Breach Threshold"
            }

            LanguageContext.PROFILE -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Profile" }
                HorrorLevel.SUBTLE -> "Identity"
                HorrorLevel.UNEASY -> "Voyager Node"
                HorrorLevel.ANOMALOUS -> "Vessel Telemetry"
                HorrorLevel.DEEP -> "Resonance Pattern"
                HorrorLevel.MAXIMUM -> "Subject Manifest"
            }

            LanguageContext.MESSAGE -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Message" }
                HorrorLevel.SUBTLE -> "Direct Signal"
                HorrorLevel.UNEASY -> "Transmission"
                HorrorLevel.ANOMALOUS -> "Resonance Echo"
                HorrorLevel.DEEP -> "Encrypted Wave"
                HorrorLevel.MAXIMUM -> "Sub-spatial Whisper"
            }

            LanguageContext.COMMUNITY -> when (horrorLevel) {
                HorrorLevel.NORMAL -> defaultFallback.ifEmpty { "Community" }
                HorrorLevel.SUBTLE -> "Circle"
                HorrorLevel.UNEASY -> "Sector Hub"
                HorrorLevel.ANOMALOUS -> "Harmonic Enclave"
                HorrorLevel.DEEP -> "Order of Alignment"
                HorrorLevel.MAXIMUM -> "Collective Singularity"
            }

            LanguageContext.ANOMALY -> when (horrorLevel) {
                HorrorLevel.NORMAL -> ""
                HorrorLevel.SUBTLE -> "Faint fluctuation detected."
                HorrorLevel.UNEASY -> "Anomalous reading registered in sector."
                HorrorLevel.ANOMALOUS -> "Dimensional rift active nearby."
                HorrorLevel.DEEP -> "Reality fracture expanding."
                HorrorLevel.MAXIMUM -> "CRITICAL: The fabric has unraveled."
            }

            LanguageContext.LORE -> when (horrorLevel) {
                HorrorLevel.NORMAL -> ""
                HorrorLevel.SUBTLE -> "Fragment 01: The first cycle began in silence."
                HorrorLevel.UNEASY -> "Fragment 07: They built vessels to survive the quiet."
                HorrorLevel.ANOMALOUS -> "Fragment 19: The rift does not divide space; it remembers it."
                HorrorLevel.DEEP -> "Fragment 42: What you are reading was written before you arrived."
                HorrorLevel.MAXIMUM -> "Fragment 99: You were never outside the vessel."
            }

            LanguageContext.NORMAL -> defaultFallback
        }
    }
}
