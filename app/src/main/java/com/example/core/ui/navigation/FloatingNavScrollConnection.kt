package com.example.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Manages the visibility and scroll response of the VOID floating navigation island.
 *
 * Implements debounced hysteresis so that small scroll deltas or accidental finger twitches
 * do not trigger jittery animations.
 */
@Stable
class FloatingNavScrollState(
    private val scrollThresholdPx: Float
) : NestedScrollConnection {

    var isVisible by mutableStateOf(true)
        private set

    private var accumulatedDelta by mutableFloatStateOf(0f)

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val deltaY = available.y

        // Only react to direct user input (finger drags/flings)
        if (source == NestedScrollSource.UserInput) {
            if (deltaY < -4f) {
                // Scrolling DOWN (content moves up) -> intent to hide
                if (accumulatedDelta > 0) accumulatedDelta = 0f
                accumulatedDelta += deltaY

                if (-accumulatedDelta > scrollThresholdPx) {
                    if (isVisible) {
                        isVisible = false
                    }
                    accumulatedDelta = 0f
                }
            } else if (deltaY > 4f) {
                // Scrolling UP (content moves down) -> intent to show
                if (accumulatedDelta < 0) accumulatedDelta = 0f
                accumulatedDelta += deltaY

                if (accumulatedDelta > scrollThresholdPx * 0.65f) {
                    if (!isVisible) {
                        isVisible = true
                    }
                    accumulatedDelta = 0f
                }
            }
        }

        // Do not consume scroll deltas so the child LazyColumn scrolls naturally
        return Offset.Zero
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        // If the user reaches the top edge or overscrolls upwards, promptly restore navigation
        if (available.y > 0f && !isVisible) {
            isVisible = true
            accumulatedDelta = 0f
        }
        return Offset.Zero
    }

    fun show() {
        isVisible = true
        accumulatedDelta = 0f
    }

    fun hide() {
        isVisible = false
        accumulatedDelta = 0f
    }
}

/**
 * Creates and remembers a [FloatingNavScrollState] with density-scaled hysteresis threshold.
 */
@Composable
fun rememberFloatingNavScrollState(
    threshold: Dp = 48.dp
): FloatingNavScrollState {
    val density = LocalDensity.current
    val thresholdPx = with(density) { threshold.toPx() }
    return remember(thresholdPx) {
        FloatingNavScrollState(scrollThresholdPx = thresholdPx)
    }
}
