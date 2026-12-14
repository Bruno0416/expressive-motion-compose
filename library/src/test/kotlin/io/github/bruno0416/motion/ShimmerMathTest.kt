// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import org.junit.Test

class ShimmerMathTest {
    private val width = 300f
    private val band = ShimmerMath.bandWidth(width, 0.5f)

    @Test
    fun bandIsTheFractionOfTheWidth() {
        assertEquals(150f, band)
        assertEquals(0f, ShimmerMath.bandWidth(width, 0f))
    }

    @Test
    fun cycleStartsFullyBeforeAndEndsFullyPastTheElement() {
        assertEquals(-band, ShimmerMath.bandOffset(0f, width, band))
        assertEquals(width, ShimmerMath.bandOffset(1f, width, band))
    }

    @Test
    fun bandCentreCrossesTheElementCentreHalfway() {
        val start = ShimmerMath.bandOffset(0.5f, width, band)
        assertEquals(width / 2f, start + band / 2f)
    }

    @Test
    fun sweepMovesForwardAtConstantSpeed() {
        val step = ShimmerMath.bandOffset(0.1f, width, band) - ShimmerMath.bandOffset(0f, width, band)
        for (i in 1..9) {
            val d = ShimmerMath.bandOffset((i + 1) / 10f, width, band) - ShimmerMath.bandOffset(i / 10f, width, band)
            org.junit.Assert.assertEquals(step, d, 1e-3f)
        }
    }

    @Test
    fun theCycleIsTheShimmerToken() {
        assertEquals(1400, MotionTokens.Transition.ShimmerCycle)
    }
}
