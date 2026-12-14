// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals as assertNear
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedImageFlightMathTest {
    private val origin = Offset(0f, 48f)
    private val fitted = Rect(0f, 400f, 1080f, 1500f)
    private val tile = Rect(540f, 200f, 800f, 500f)
    private val corner = 24f

    private fun screenClip(p: Float, target: Rect? = tile): Rect {
        val f = SharedImageFlightMath.frame(fitted, target, p, corner, origin)
        return f.toRoot(f.clipRect, origin)
    }

    private fun assertRect(expected: Rect, actual: Rect, eps: Float = 0.01f) {
        assertNear(expected.left.toDouble(), actual.left.toDouble(), eps.toDouble())
        assertNear(expected.top.toDouble(), actual.top.toDouble(), eps.toDouble())
        assertNear(expected.right.toDouble(), actual.right.toDouble(), eps.toDouble())
        assertNear(expected.bottom.toDouble(), actual.bottom.toDouble(), eps.toDouble())
    }

    @Test
    fun progressZeroIsTheIdentity() {
        val f = SharedImageFlightMath.frame(fitted, tile, 0f, corner, origin)
        assertEquals(1f, f.scale)
        assertEquals(Offset.Zero, f.translation)
        assertEquals(1f, f.alpha)
        assertEquals(0f, f.cornerRadius)
        assertRect(fitted, f.toRoot(f.clipRect, origin))
    }

    @Test
    fun progressOneCropsThePictureToTheTile() {
        val f = SharedImageFlightMath.frame(fitted, tile, 1f, corner, origin)
        assertRect(tile, f.toRoot(f.clipRect, origin))
        // The scaled picture covers the tile: it is at least as large in both axes.
        assertTrue(fitted.width * f.scale >= tile.width - 0.01f)
        assertTrue(fitted.height * f.scale >= tile.height - 0.01f)
        assertNear(corner.toDouble(), (f.cornerRadius * f.scale).toDouble(), 0.001)
        assertEquals(1f, f.alpha)
    }

    @Test
    fun pictureStaysCentredOnTheWindow() {
        for (p in listOf(0.2f, 0.5f, 1f)) {
            val f = SharedImageFlightMath.frame(fitted, tile, p, corner, origin)
            val centreOnScreen = origin + f.translation + (fitted.center - origin) * f.scale
            val window = f.toRoot(f.clipRect, origin)
            assertNear(window.center.x.toDouble(), centreOnScreen.x.toDouble(), 0.01)
            assertNear(window.center.y.toDouble(), centreOnScreen.y.toDouble(), 0.01)
        }
    }

    @Test
    fun fortyPercentIsFortyPercentOfTheWay() {
        val clip = screenClip(0.4f)
        assertNear((fitted.left + (tile.left - fitted.left) * 0.4f).toDouble(), clip.left.toDouble(), 0.01)
        assertNear((fitted.top + (tile.top - fitted.top) * 0.4f).toDouble(), clip.top.toDouble(), 0.01)
        assertNear((fitted.right + (tile.right - fitted.right) * 0.4f).toDouble(), clip.right.toDouble(), 0.01)
    }

    @Test
    fun clipMovesMonotonicallyAndContinuously() {
        var previous = screenClip(0f)
        var p = 0.05f
        while (p <= 1.0001f) {
            val now = screenClip(p.coerceAtMost(1f))
            assertTrue(now.left >= previous.left - 0.01f, "left monotonic at $p")
            assertTrue(now.top <= previous.top + 0.01f, "top monotonic at $p")
            assertTrue(now.right <= previous.right + 0.01f, "right monotonic at $p")
            assertTrue(now.bottom <= previous.bottom + 0.01f, "bottom monotonic at $p")
            // 5 % of the progress moves an edge by at most 5 % of the largest delta (plus slack).
            assertTrue(now.left - previous.left <= 0.05f * 540f + 1f, "left step bounded at $p")
            assertTrue(previous.right - now.right <= 0.05f * 280f + 1f, "right step bounded at $p")
            previous = now
            p += 0.05f
        }
    }

    @Test
    fun progressIsClamped() {
        assertRect(screenClip(1f), screenClip(3f))
        assertRect(screenClip(0f), screenClip(-1f))
    }

    @Test
    fun withoutTargetItScalesAroundTheCentreAndFades() {
        val f = SharedImageFlightMath.frame(fitted, null, 0.5f, corner, origin)
        assertNear(0.925, f.scale.toDouble(), 1e-4)
        assertNear(0.5, f.alpha.toDouble(), 1e-4)
        val window = f.toRoot(f.clipRect, origin)
        assertNear(fitted.center.x.toDouble(), window.center.x.toDouble(), 0.01)
        assertNear(fitted.center.y.toDouble(), window.center.y.toDouble(), 0.01)
        assertNear((fitted.width * 0.925f).toDouble(), window.width.toDouble(), 0.01)
        val end = SharedImageFlightMath.frame(fitted, null, 1f, corner, origin)
        assertNear(0.85, end.scale.toDouble(), 1e-4)
        assertEquals(0f, end.alpha)
    }

    @Test
    fun crossfadeOnlyChangesAlpha() {
        val f = SharedImageFlightMath.crossfade(0.25f)
        assertEquals(1f, f.scale)
        assertEquals(Offset.Zero, f.translation)
        assertEquals(0.75f, f.alpha)
    }

    @Test
    fun releaseContinuesFromTheReleasedProgressWithoutAJump() {
        for (from in listOf(0.1f, 0.25f, 0.5f, 0.75f)) {
            assertNear(from.toDouble(), ViewerProgressMath.afterRelease(from, from).toDouble(), 1e-6)
        }
    }

    @Test
    fun commitRunsMonotonicallyToOneFromTheVisualValue() {
        val from = 0.5f
        val shown = 0.46f // the spring-followed value on screen at release
        assertNear(shown.toDouble(), ViewerProgressMath.afterRelease(from, from, shown).toDouble(), 1e-6)
        var last = shown
        for (i in 1..50) {
            val v = ViewerProgressMath.afterRelease(from + (1f - from) * i / 50f, from, shown)
            assertTrue("commit must not go back", v >= last - 1e-6f)
            assertTrue(v <= 1f)
            last = v
        }
        assertNear(1.0, last.toDouble(), 1e-5)
    }

    @Test
    fun beforeTheTransitionMovesOnTheReleasedValueIsHeld() {
        assertNear(0.4, ViewerProgressMath.afterRelease(0.2f, 0.5f, 0.4f).toDouble(), 1e-6)
    }

    @Test
    fun releaseHasNoFirstFrameLeapAndSettlesGently() {
        // 300 ms at 60 Hz is 18 frames; from 0.5 the first frame must move under 5 % of the way
        // left, and the last frame under 3 %.
        val from = 0.5f
        val first = ViewerProgressMath.afterRelease(from + (1f - from) / 18f, from) - from
        assertTrue(first < 0.05f * (1f - from))
        val beforeLast = ViewerProgressMath.afterRelease(from + (1f - from) * 17f / 18f, from)
        assertTrue(1f - beforeLast < 0.03f)
    }

    @Test
    fun handoffStartsAtTheValueOnScreenAndKeepsFullControl() {
        val base = 0.33f
        assertNear(base.toDouble(), ViewerProgressMath.handoff(0f, base).toDouble(), 1e-6)
        assertNear(1.0, ViewerProgressMath.handoff(1f, base).toDouble(), 1e-6)
        var last = base
        for (i in 1..20) {
            val v = ViewerProgressMath.handoff(i / 20f, base)
            assertTrue("handoff must be monotonic", v >= last)
            last = v
        }
    }

    @Test
    fun handoffFromAPartialPeekHasNoJump() {
        // Real progress arriving mid-peek: the first small progress stays next to what is shown.
        val shown = 0.18f
        assertTrue(ViewerProgressMath.handoff(0.01f, shown) - shown < 0.01f)
    }
}
