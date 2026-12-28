package com.example.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.core.ui.environment.EnvironmentalBackdrop
import com.example.core.ui.environment.EnvironmentState
import com.example.core.ui.environment.LocalVoidEnvironment
import com.example.core.ui.environment.VisualTheme
import com.example.core.ui.motion.LocalVoidMotion
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.motion.VoidMotion

/**
 * VOID Horror Intensity Level
 *
 * Controls the intensity of anomalies, lore events, and unusual UI behaviors.
 * ARCHITECTURAL RULE: Horror Level MUST NOT be coupled to visual theme colors.
 * A user can pair any Horror Level with any Visual Theme (e.g. UNHINGED + Sky).
 */
enum class HorrorLevel {
    OFF,
    SUBTLE,
    MEDIUM,
    UNHINGED
}

val LocalHorrorLevel = staticCompositionLocalOf { HorrorLevel.OFF }

/**
 * VOID Theme Object
 *
 * Provides direct access to semantic tokens throughout Composables:
 * - VoidTheme.colors
 * - VoidTheme.typography
 * - VoidTheme.shapes
 * - VoidTheme.spacing
 * - VoidTheme.borders
 * - VoidTheme.motion
 * - VoidTheme.visualTheme
 * - VoidTheme.horrorLevel
 */
object VoidTheme {
    val colors: VoidColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidColors.current

    val typography: VoidTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidTypography.current

    val shapes: VoidShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidShapes.current

    val spacing: VoidSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidSpacing.current

    val borders: VoidBorders
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidBorders.current

    val motion: VoidMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidMotion.current

    val visualTheme: VisualTheme
        @Composable
        @ReadOnlyComposable
        get() = LocalVoidEnvironment.current.visualTheme

    val horrorLevel: HorrorLevel
        @Composable
        @ReadOnlyComposable
        get() = LocalHorrorLevel.current
}

/**
 * Root VOID Theme Composable
 *
 * Integrates:
 * - Canonical Visual Themes (Night Forest by default, Sky)
 * - Decoupled Horror Level
 * - User Accent customization
 * - Motion Level
 * - Environmental Backdrop
 * - Full Material 3 interoperability
 */
@Composable
fun VoidTheme(
    visualTheme: VisualTheme = VisualTheme.NIGHT_FOREST,
    horrorLevel: HorrorLevel = HorrorLevel.OFF,
    accent: VoidAccent = VoidAccent.Default,
    motionLevel: MotionLevel = MotionLevel.NORMAL,
    layoutDensity: LayoutDensity = LayoutDensity.BALANCED,
    glassOpacity: Float = 1.0f,
    borderIntensity: Float = 1.0f,
    atmosphereIntensity: Float = 1.0f,
    customColorScheme: VoidColorScheme? = null,
    enableEnvironmentalBackdrop: Boolean = false,
    darkTheme: Boolean = customColorScheme?.isDark ?: (visualTheme == VisualTheme.NIGHT_FOREST),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current

    // Resolve VOID semantic color scheme
    val baseVoidColors = customColorScheme ?: when (visualTheme) {
        VisualTheme.NIGHT_FOREST -> nightForestColorScheme(accent)
        VisualTheme.SKY -> skyColorScheme(accent)
    }

    // Apply global glass opacity customization to glass surfaces
    val voidColors = if (glassOpacity != 1.0f) {
        baseVoidColors.copy(
            glassSurface = baseVoidColors.glassSurface.copy(
                alpha = (baseVoidColors.glassSurface.alpha * glassOpacity).coerceIn(0.15f, 0.98f)
            ),
            glassSurfaceElevated = baseVoidColors.glassSurfaceElevated.copy(
                alpha = (baseVoidColors.glassSurfaceElevated.alpha * glassOpacity).coerceIn(0.20f, 0.98f)
            )
        )
    } else {
        baseVoidColors
    }

    // Material 3 ColorScheme mapping
    val baseMaterialScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> voidColors.toMaterialColorScheme()
    }

    val materialColorScheme = if (enableEnvironmentalBackdrop) {
        baseMaterialScheme.copy(
            background = Color.Transparent,
            surface = voidColors.glassSurface,
            surfaceVariant = voidColors.glassSurfaceElevated,
            surfaceContainer = voidColors.glassSurface,
            surfaceContainerLow = voidColors.glassSurface,
            surfaceContainerHigh = voidColors.glassSurfaceElevated,
            surfaceContainerHighest = voidColors.glassSurfaceElevated
        )
    } else {
        baseMaterialScheme
    }

    val voidTypography = VoidTypography()
    val voidShapes = VoidShapes()
    val voidSpacing = VoidSpacing.create(layoutDensity)
    val voidBorders = VoidBorders.create(voidColors, intensityMultiplier = borderIntensity)
    val voidMotion = VoidMotion(level = motionLevel)
    val environmentState = EnvironmentState(visualTheme = visualTheme, ambientIntensity = atmosphereIntensity)

    CompositionLocalProvider(
        LocalVoidColors provides voidColors,
        LocalVoidTypography provides voidTypography,
        LocalVoidShapes provides voidShapes,
        LocalVoidSpacing provides voidSpacing,
        LocalVoidBorders provides voidBorders,
        LocalVoidMotion provides voidMotion,
        LocalHorrorLevel provides horrorLevel,
        LocalVoidEnvironment provides environmentState
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = voidTypography.toMaterialTypography(),
            shapes = voidShapes.toMaterialShapes()
        ) {
            if (enableEnvironmentalBackdrop) {
                EnvironmentalBackdrop(theme = visualTheme) {
                    content()
                }
            } else {
                content()
            }
        }
    }
}
