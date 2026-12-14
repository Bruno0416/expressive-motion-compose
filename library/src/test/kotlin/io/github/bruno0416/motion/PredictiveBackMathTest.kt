// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import org.junit.Assert.assertEquals as assertNear
import org.junit.Test

class PredictiveBackMathTest {
    private val minScale = MotionTokens.Scale.PredictiveBack
    private val corner = 84f // 28 dp at 3x density

    @Test
    fun atRestThereIsNoPreview() {
        assertEquals(1f, PredictiveBackMath.scale(0f, minScale))
        assertEquals(0f, PredictiveBackMath.cornerRadius(0f, corner))
    }

    @Test
    fun fullyProgressedReachesTheTokens() {
        assertEquals(0.9f, PredictiveBackMath.scale(1f, minScale))
        assertEquals(corner, PredictiveBackMath.cornerRadius(1f, corner))
    }

    @Test
    fun previewIsProportionalToTheGesture() {
        assertNear(0.95f, PredictiveBackMath.scale(0.5f, minScale), 1e-6f)
        assertNear(21f, PredictiveBackMath.cornerRadius(0.25f, corner), 1e-4f)
    }

    @Test
    fun progressOutsideTheRangeIsClamped() {
        assertEquals(1f, PredictiveBackMath.scale(-0.3f, minScale))
        assertEquals(0.9f, PredictiveBackMath.scale(1.7f, minScale))
        assertEquals(corner, PredictiveBackMath.cornerRadius(4f, corner))
    }

    @Test
    fun scaleShrinksMonotonicallyAndCornersGrowMonotonically() {
        var lastScale = 1f
        var lastCorner = 0f
        for (i in 1..20) {
            val p = i / 20f
            val s = PredictiveBackMath.scale(p, minScale)
            val c = PredictiveBackMath.cornerRadius(p, corner)
            assertTrue(s <= lastScale, "scale must not grow at $p")
            assertTrue(c >= lastCorner, "corner must not shrink at $p")
            lastScale = s
            lastCorner = c
        }
    }
}
