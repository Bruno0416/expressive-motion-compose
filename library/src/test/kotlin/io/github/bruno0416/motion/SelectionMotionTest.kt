// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.SpringSpec
import org.junit.Test

class SelectionMotionTest {
    // Three 100-wide segments separated by 10: [0,100] [110,210] [220,320].
    private val start = { i: Int -> i * 110f }
    private val end = { i: Int -> i * 110f + 100f }

    private fun span(position: Float, stretch: Float) = SelectionMotion.span(position, 3, stretch, start, end)

    @Test
    fun positionAddsTheOffsetAndClampsToTheSegments() {
        assertEquals(1.25f, SelectionMotion.position(page = 1, offsetFraction = 0.25f, count = 3))
        assertEquals(0.5f, SelectionMotion.position(page = 1, offsetFraction = -0.5f, count = 3))
        assertEquals(0f, SelectionMotion.position(page = 0, offsetFraction = -0.3f, count = 3))
        assertEquals(2f, SelectionMotion.position(page = 2, offsetFraction = 0.3f, count = 3))
        assertEquals(0f, SelectionMotion.position(page = 0, offsetFraction = 0f, count = 0))
    }

    @Test
    fun weightIsOneOnTheSegmentAndZeroOneSegmentAway() {
        assertEquals(1f, SelectionMotion.weight(1f, 1))
        assertEquals(0.75f, SelectionMotion.weight(1.25f, 1))
        assertEquals(0.25f, SelectionMotion.weight(1.25f, 2))
        assertEquals(0f, SelectionMotion.weight(1.25f, 0))
        assertEquals(0f, SelectionMotion.weight(0f, 2))
    }

    @Test
    fun atRestTheSpanIsExactlyTheSegment() {
        for (stretch in listOf(0f, SelectionMotion.IndicatorStretch, 1f)) {
            assertEquals(SelectionSpan(0f, 100f), span(0f, stretch))
            assertEquals(SelectionSpan(110f, 210f), span(1f, stretch))
            assertEquals(SelectionSpan(220f, 320f), span(2f, stretch))
        }
    }

    @Test
    fun withoutStretchTheIndicatorOnlyTranslates() {
        val half = span(0.5f, 0f)
        assertEquals(SelectionSpan(55f, 155f), half)
        assertEquals(100f, span(1.3f, 0f).width, "width is constant without stretch")
    }

    @Test
    fun stretchMakesTheIndicatorWiderMidwayInBothDirections() {
        val forward = span(0.5f, 1f)
        // Start edge at a quarter of the travel, end edge at three quarters.
        assertEquals(27.5f, forward.start)
        assertEquals(182.5f, forward.end)
        assertTrue(forward.width > 100f)
        // The span depends only on the position, so a backward travel mirrors it: there the start
        // edge leads (already three quarters of the way back at the midpoint).
        val early = span(0.2f, 1f)
        assertTrue(early.end - 100f > early.start - 0f, "the leading edge moves first")
    }

    @Test
    fun spanEdgesAreMonotonicAndClamped() {
        var previous = span(0f, SelectionMotion.IndicatorStretch)
        var p = 0f
        while (p <= 2f) {
            val current = span(p, SelectionMotion.IndicatorStretch)
            assertTrue(current.start >= previous.start && current.end >= previous.end, "monotonic at $p")
            previous = current
            p += 0.05f
        }
        assertEquals(SelectionSpan(0f, 100f), span(-0.4f, 1f))
        assertEquals(SelectionSpan(220f, 320f), span(2.3f, 1f))
        assertEquals(SelectionSpan(5f, 9f), SelectionMotion.span(0.7f, 1, 1f, { 5f }, { 9f }))
    }

    @Test
    fun reducedMotionRemovesStretchAndOvershoot() {
        assertEquals(SelectionMotion.IndicatorStretch, SelectionMotion.stretch(reducedMotion = false))
        assertEquals(0f, SelectionMotion.stretch(reducedMotion = true))

        val settle = SelectionMotion.settleSpec(reducedMotion = false) as SpringSpec<Float>
        assertEquals(MotionTokens.Spring.GentleStiffness, settle.stiffness)
        assertEquals(MotionTokens.Spring.GentleDamping, settle.dampingRatio)
        val settleReduced = SelectionMotion.settleSpec(reducedMotion = true) as SpringSpec<Float>
        assertEquals(MotionTokens.Spring.ReducedDamping, settleReduced.dampingRatio)
        assertTrue(settleReduced.stiffness >= MotionTokens.Spring.ReducedMinStiffness)

        val indicator = SelectionMotion.indicatorSpec(reducedMotion = false) as SpringSpec<Float>
        assertEquals(MotionTokens.Spring.ExpressiveDamping, indicator.dampingRatio)
        val indicatorReduced = SelectionMotion.indicatorSpec(reducedMotion = true) as SpringSpec<Float>
        assertEquals(MotionTokens.Spring.ReducedDamping, indicatorReduced.dampingRatio)
    }
}
