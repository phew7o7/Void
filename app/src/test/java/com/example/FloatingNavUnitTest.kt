package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp
import com.example.core.ui.components.FloatingNavPlacement
import com.example.core.ui.components.FloatingNavTokens
import com.example.core.ui.motion.MotionLevel
import com.example.core.ui.motion.VoidMotion
import com.example.core.ui.navigation.CanonicalVoidDestinations
import com.example.core.ui.navigation.FloatingNavScrollState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FloatingNavUnitTest {

    // -------------------------------------------------------------
    // 1. CANONICAL DESTINATIONS
    // -------------------------------------------------------------

    @Test
    fun canonicalDestinations_containExactRequiredDestinations() {
        assertEquals(4, CanonicalVoidDestinations.size)

        val routes = CanonicalVoidDestinations.map { it.route }
        assertEquals(listOf("feed", "search", "notifications", "profile"), routes)

        // Ensure test tags are distinct and well-formed
        val tags = CanonicalVoidDestinations.map { it.testTag }
        assertEquals(4, tags.toSet().size)
        assertTrue(tags.all { it.startsWith("floating_nav_item_") })
    }

    // -------------------------------------------------------------
    // 2. FLOATING NAV TOKENS & GEOMETRY
    // -------------------------------------------------------------

    @Test
    fun floatingNavTokens_haveValidProportions() {
        val tokens = FloatingNavTokens()
        assertEquals(64.dp, tokens.barHeight)
        assertEquals(16.dp, tokens.floatingMarginBottom)
        assertEquals(24.dp, tokens.floatingMarginHorizontal)
        assertEquals(FloatingNavPlacement.BOTTOM, tokens.defaultPlacement)

        // Placements enum supports bottom and side rail
        val placements = FloatingNavPlacement.entries
        assertTrue(placements.contains(FloatingNavPlacement.BOTTOM))
        assertTrue(placements.contains(FloatingNavPlacement.SIDE_RAIL))
    }

    // -------------------------------------------------------------
    // 3. SCROLL HYSTERESIS & DEBOUNCING
    // -------------------------------------------------------------

    @Test
    fun scrollState_initialState_isVisible() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)
        assertTrue("Navigation island should initially be visible", scrollState.isVisible)
    }

    @Test
    fun scrollState_tinyDeltas_doNotTriggerHide() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)

        // Small downward scroll deltas (below threshold)
        scrollState.onPreScroll(Offset(0f, -20f), NestedScrollSource.UserInput)
        scrollState.onPreScroll(Offset(0f, -30f), NestedScrollSource.UserInput)

        assertTrue("Small scrolls below threshold must not hide navigation", scrollState.isVisible)
    }

    @Test
    fun scrollState_downwardScrollExceedingThreshold_hidesNavigation() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)

        // Cumulative downward scrolls exceeding 100px
        scrollState.onPreScroll(Offset(0f, -60f), NestedScrollSource.UserInput)
        scrollState.onPreScroll(Offset(0f, -50f), NestedScrollSource.UserInput)

        assertFalse("Navigation should hide after scrolling down past threshold", scrollState.isVisible)
    }

    @Test
    fun scrollState_upwardScrollAfterHiding_smoothlyRestoresNavigation() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)

        // Hide navigation first
        scrollState.onPreScroll(Offset(0f, -120f), NestedScrollSource.UserInput)
        assertFalse(scrollState.isVisible)

        // Scroll upward exceeding recovery threshold (65px)
        scrollState.onPreScroll(Offset(0f, 40f), NestedScrollSource.UserInput)
        assertFalse("Small upward scroll shouldn't twitch", scrollState.isVisible)

        scrollState.onPreScroll(Offset(0f, 35f), NestedScrollSource.UserInput)
        assertTrue("Upward scroll past threshold must restore navigation", scrollState.isVisible)
    }

    @Test
    fun scrollState_manualShowAndHide_overrideScrollState() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)

        scrollState.hide()
        assertFalse(scrollState.isVisible)

        scrollState.show()
        assertTrue(scrollState.isVisible)
    }

    @Test
    fun scrollState_ignoresNonUserInputSources() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)

        // Side-effects or programmatic scrolls from Fling/Animation should not accidentally hide nav
        scrollState.onPreScroll(Offset(0f, -200f), NestedScrollSource.SideEffect)
        assertTrue("Side effect scroll deltas must be ignored", scrollState.isVisible)
    }

    @Test
    fun scrollState_onPostScroll_overscrollAtTop_promptlyRestoresNavigation() {
        val scrollState = FloatingNavScrollState(scrollThresholdPx = 100f)

        // Hide navigation first
        scrollState.onPreScroll(Offset(0f, -150f), NestedScrollSource.UserInput)
        assertFalse(scrollState.isVisible)

        // Overscroll at the top of list
        scrollState.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(0f, 25f),
            source = NestedScrollSource.UserInput
        )
        assertTrue("Overscroll upwards at top of list must restore navigation", scrollState.isVisible)
    }

    // -------------------------------------------------------------
    // 4. MOTION LEVELS & ACCESSIBILITY
    // -------------------------------------------------------------

    @Test
    fun motionLevels_areHandledCleanly() {
        val motionOff = VoidMotion(level = MotionLevel.OFF)
        val motionReduced = VoidMotion(level = MotionLevel.REDUCED)
        val motionNormal = VoidMotion(level = MotionLevel.NORMAL)
        val motionEnhanced = VoidMotion(level = MotionLevel.ENHANCED)

        assertNotNull(motionOff)
        assertNotNull(motionReduced)
        assertNotNull(motionNormal)
        assertNotNull(motionEnhanced)
    }
}
