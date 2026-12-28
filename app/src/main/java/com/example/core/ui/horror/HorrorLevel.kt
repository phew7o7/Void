package com.example.core.ui.horror

import androidx.compose.runtime.Immutable

/**
 * VOID Horror & Reality-Layer Intensity Scale
 *
 * Strictly independent of visual themes (Night Forest or Sky).
 * Level 0 guarantees a completely normal, familiar social application experience.
 * Levels 1 through 5 introduce progressively layered environmental, linguistic, and ARG anomalies
 * while strictly adhering to Safe Effect Boundaries.
 */
@Immutable
enum class HorrorLevel(
    val value: Int,
    val title: String,
    val subtitle: String
) {
    NORMAL(
        0,
        "Normal",
        "Standard VOID. No disturbing anomalies or altered reality."
    ),
    SUBTLE(
        1,
        "Subtle",
        "Very subtle atmospheric changes and faint wording shifts."
    ),
    UNEASY(
        2,
        "Uneasy",
        "Noticeable anomalies, unusual loading states, subtle UI inconsistencies."
    ),
    ANOMALOUS(
        3,
        "Anomalous",
        "Active anomaly layer, environmental changes, altered system language."
    ),
    DEEP(
        4,
        "Deep",
        "Strong anomaly experience, deeper interactions, contextual lore fragments."
    ),
    MAXIMUM(
        5,
        "Maximum",
        "Maximum VOID anomaly experience. Reality matrix destabilized."
    );

    fun isAtLeast(level: HorrorLevel): Boolean = this.value >= level.value

    companion object {
        fun fromValue(value: Int): HorrorLevel {
            return entries.firstOrNull { it.value == value } ?: NORMAL
        }

        fun fromName(name: String?): HorrorLevel {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NORMAL
        }
    }
}
