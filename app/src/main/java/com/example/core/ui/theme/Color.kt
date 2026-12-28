package com.example.core.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * VOID Canonical Color System
 *
 * Establishes palette tokens for canonical VOID themes:
 * 1. NIGHT FOREST (Translucent obsidian, deep spruce, soft white, restrained pine/mist/ember)
 * 2. SKY (Alabaster, airy daylight cyan, soft cloud white, slate text)
 *
 * Along with customizable accent presets.
 */

// Legacy color aliases retained to prevent breaking any third-party or template references
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// -------------------------------------------------------------
// NIGHT FOREST (Canonical Default Theme)
// -------------------------------------------------------------
object NightForestPalette {
    // ---------------------------------------------------------
    // 90%: Overwhelmingly Black / Near-Black / Charcoal Neutral Base
    // ---------------------------------------------------------
    val Obsidian = Color(0xFF070809)              // Pure deep black (90% darkness base)
    val SpruceDark = Color(0xFF0E1012)            // Dark smoked charcoal surface
    val SpruceElevated = Color(0xFF15181A)        // Elevated smoked charcoal surface / card base
    val GlassSurface = Color(0xCC0D0E10)          // Translucent dark smoked glass (80% alpha)
    val GlassSurfaceElevated = Color(0xD9141618)  // Elevated dark smoked glass (85% alpha)

    // Aliases for clear semantic readability
    val SurfaceDark = SpruceDark
    val SurfaceElevated = SpruceElevated

    // ---------------------------------------------------------
    // 8%: Soft Moonlight White, Cool Gray, Muted Atmospheric Tones
    // ---------------------------------------------------------
    val TextPrimary = Color(0xFFEDEDED)           // Crisp soft moonlight white (neutral)
    val TextSecondary = Color(0xFFA0A5A8)         // Cool neutral atmospheric gray
    val TextMuted = Color(0xFF64686C)             // Subdued neutral slate gray

    // ---------------------------------------------------------
    // Default VOID Accent (Restrained, works against black)
    // ---------------------------------------------------------
    val DefaultAccent = Color(0xFF8E9BA6)         // Restrained moonlight slate / cool mist
    val DefaultAccentBright = Color(0xFFD6DFE8)   // Active / highlight moonlight white
    val MistBlue = Color(0xFF4A7285)              // Restrained night blue
    val EmberRed = Color(0xFF8C3E42)              // Restrained red (status / warning / error)
    val ForestWarning = Color(0xFF9E7C3E)         // Restrained amber warning
    val ForestSuccess = Color(0xFF4A7A5D)         // Restrained muted green success

    // Retained for custom "Pine Forest" accent option
    val PineAccent = Color(0xFF3E6B52)            // Restrained pine accent (only when selected by user)
    val PineAccentBright = Color(0xFF5CA37E)      // Active pine (only when selected by user)

    // ---------------------------------------------------------
    // Borders & Environmental Tint (2%: Barely Perceptible Atmospheric Touch)
    // ---------------------------------------------------------
    val BorderSubtle = Color(0x1AEDEDED)          // 10% soft white/gray (neutral)
    val BorderStandard = Color(0x2BEDEDED)        // 17% soft white/gray (neutral)
    val BorderHighlight = Color(0x4DD6DFE8)       // Moonlight highlight border
    val EnvironmentalTint = Color(0x14101A14)     // Barely perceptible deep forest breath (8% alpha)
    val Overlay = Color(0xB3000000)               // Smoked black modal backdrop (70% pure black)
}

// -------------------------------------------------------------
// SKY (Canonical Light Counterpart)
// -------------------------------------------------------------
object SkyPalette {
    // Backgrounds & Surfaces
    val Alabaster = Color(0xFFF7FAFC)             // Soft airy daylight base
    val CloudSurface = Color(0xFFFFFFFF)          // Crisp cloud surface
    val SkyElevated = Color(0xFFEDF3F7)           // Elevated daylight surface
    val GlassSurface = Color(0xCCF0F5FA)          // Translucent daylight glass
    val GlassSurfaceElevated = Color(0xE6FFFFFF)  // Elevated daylight glass

    // Typography & Content
    val TextPrimary = Color(0xFF16212B)           // Deep slate primary text
    val TextSecondary = Color(0xFF55697A)         // Daylight secondary text
    val TextMuted = Color(0xFF8E9EA9)             // Subtle cloud-gray text

    // Accents & Atmosphere
    val SkyBlue = Color(0xFF2B6B94)               // Restrained sky blue accent
    val SkyBlueBright = Color(0xFF388BBD)         // Active daylight blue
    val DaylightCyan = Color(0xFF4E9FB8)          // Serene atmospheric cyan
    val SunsetRed = Color(0xFFBA4A4E)             // Restrained sunset red (error)
    val SunlightAmber = Color(0xFFB57C26)         // Daylight amber warning
    val MeadowGreen = Color(0xFF3E875C)           // Restrained meadow green success

    // Borders & Environmental Tint
    val BorderSubtle = Color(0x1F2B6B94)          // 12% sky blue border
    val BorderStandard = Color(0x332B6B94)        // 20% sky blue border
    val BorderHighlight = Color(0x66388BBD)       // Accent highlight border
    val EnvironmentalTint = Color(0x2BD0E6F7)     // Daylight atmosphere aura
    val Overlay = Color(0x4D000000)               // Light modal backdrop
}

// -------------------------------------------------------------
// ACCENT PRESETS (User-customizable accent tokens)
// -------------------------------------------------------------
enum class VoidAccent(
    val id: String,
    val label: String,
    val primary: Color,
    val bright: Color,
    val container: Color
) {
    Default(
        id = "default",
        label = "Default",
        primary = Color.Unspecified,
        bright = Color.Unspecified,
        container = Color.Unspecified
    ), // Derived from VisualTheme
    Blue(
        id = "blue",
        label = "Blue",
        primary = Color(0xFF4A7285),
        bright = Color(0xFF5F8CA3),
        container = Color(0x334A7285)
    ),
    Red(
        id = "red",
        label = "Red",
        primary = Color(0xFF8C3E42),
        bright = Color(0xFFA85358),
        container = Color(0x338C3E42)
    ),
    Pine(
        id = "pine",
        label = "Pine Forest",
        primary = Color(0xFF3E6B52),
        bright = Color(0xFF5CA37E),
        container = Color(0x333E6B52)
    ),
    SkyBlue(
        id = "sky_blue",
        label = "Sky Blue",
        primary = Color(0xFF2B6B94),
        bright = Color(0xFF388BBD),
        container = Color(0x332B6B94)
    ),
    Ember(
        id = "ember",
        label = "Ember",
        primary = Color(0xFFD46A55),
        bright = Color(0xFFE28572),
        container = Color(0x33D46A55)
    ),
    Amethyst(
        id = "amethyst",
        label = "Amethyst",
        primary = Color(0xFF845AA3),
        bright = Color(0xFF9E74BF),
        container = Color(0x33845AA3)
    ),
    Aurora(
        id = "aurora",
        label = "Aurora",
        primary = Color(0xFF3B8A74),
        bright = Color(0xFF55AB93),
        container = Color(0x333B8A74)
    ),
    Solar(
        id = "solar",
        label = "Solar",
        primary = Color(0xFFC48E28),
        bright = Color(0xFFDCA93E),
        container = Color(0x33C48E28)
    ),
    Cobalt(
        id = "cobalt",
        label = "Cobalt",
        primary = Color(0xFF2563EB),
        bright = Color(0xFF3B82F6),
        container = Color(0x332563EB)
    );

    companion object {
        fun fromId(id: String?): VoidAccent {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: Default
        }
    }
}
