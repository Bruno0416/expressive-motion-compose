// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import org.junit.Test

class AnchoredRevealMathTest {

    @Test
    fun menuEasingsStartAtZeroEndAtOneAndNeverLeaveTheUnitRange() {
        val curves = mapOf(
            "MenuEnter" to MotionTokens.Easing.MenuEnter,
            "MenuExit" to MotionTokens.Easing.MenuExit,
            "MenuStandard" to MotionTokens.Easing.MenuStandard,
        )
        for ((name, curve) in curves) {
            org.junit.Assert.assertEquals("$name at 0", 0f, curve.transform(0f), 1e-4f)
            org.junit.Assert.assertEquals("$name at 1", 1f, curve.transform(1f), 1e-4f)
            var previous = 0f
            for (step in 0..100) {
                val value = curve.transform(step / 100f)
                assertTrue(value in 0f..1f, "$name leaves 0..1 at ${step / 100f}: $value (an opacity would overshoot)")
                assertTrue(value >= previous - 1e-4f, "$name is not monotonic at ${step / 100f}")
                previous = value
            }
        }
    }

    @Test
    fun aClosedPanelAtRestIsNeverVisibleEvenWhileANoOpAnimationRuns() {
        // Regression: a freshly composed closed menu ran a 0 -> 0 animation, `isRunning` made it
        // "visible" for a frame, and the host composed a focusable popup that stole window focus
        // (an Android system back gesture in progress was then aborted).
        assertTrue(!AnchoredRevealMath.isVisible(expanded = false, panel = 0f), "closed at rest")
        assertTrue(AnchoredRevealMath.isVisible(expanded = true, panel = 0f), "opening from rest")
        assertTrue(AnchoredRevealMath.isVisible(expanded = false, panel = 0.01f), "still closing")
        assertTrue(AnchoredRevealMath.isVisible(expanded = false, panel = 1f), "closing from open")
    }

    @Test
    fun aRequestForTheStateAlreadyAtRestNeedsNoAnimation() {
        assertTrue(AnchoredRevealMath.isAtRest(expanded = false, panel = 0f, clip = 0f, content = 0f))
        assertTrue(AnchoredRevealMath.isAtRest(expanded = true, panel = 1f, clip = 1f, content = 1f))
        assertTrue(!AnchoredRevealMath.isAtRest(expanded = false, panel = 0f, clip = 0.2f, content = 0f))
        assertTrue(!AnchoredRevealMath.isAtRest(expanded = true, panel = 0f, clip = 0f, content = 0f))
    }

    @Test
    fun enterIsFastFirstAndExitIsSlowFirst() {
        assertTrue(MotionTokens.Easing.MenuEnter.transform(0.25f) > 0.6f)
        assertTrue(MotionTokens.Easing.MenuExit.transform(0.25f) < 0.1f)
    }

    @Test
    fun scaleGrowsFromTheCollapsedScaleToOneAndIsClamped() {
        assertEquals(MotionTokens.Scale.MenuCollapsed, AnchoredRevealMath.scale(0f))
        org.junit.Assert.assertEquals("halfway", 0.9f, AnchoredRevealMath.scale(0.5f), 1e-6f)
        assertEquals(1f, AnchoredRevealMath.scale(1f))
        assertEquals(1f, AnchoredRevealMath.scale(1.2f), "an overshooting input is clamped")
        assertEquals(MotionTokens.Scale.MenuCollapsed, AnchoredRevealMath.scale(-0.3f))
    }

    @Test
    fun theWindowShiftsTowardTheAnchorByTheHiddenPart() {
        assertEquals(-75f, AnchoredRevealMath.clipShift(reveal = 0.25f, height = 100f, fromTop = true))
        assertEquals(75f, AnchoredRevealMath.clipShift(reveal = 0.25f, height = 100f, fromTop = false))
        assertEquals(0f, AnchoredRevealMath.clipShift(reveal = 1f, height = 100f, fromTop = true))
        assertEquals(100f, AnchoredRevealMath.clipShift(reveal = 0f, height = 100f, fromTop = false))
    }

    /**
     * The window layer is shifted by `shift` and scaled around `pivot`; the content layer undoes the
     * shift. The anchor edge of the content must land on the same place for every scale.
     */
    @Test
    fun theAnchorEdgeStaysFixedWhileTheSurfaceScales() {
        val height = 200f
        for (fromTop in listOf(true, false)) {
            for (reveal in listOf(0f, 0.3f, 0.7f, 1f)) {
                val shift = AnchoredRevealMath.clipShift(reveal, height, fromTop)
                val pivot = AnchoredRevealMath.pivotFractionY(reveal, fromTop) * height
                val anchorEdgeInContent = if (fromTop) 0f else height
                val inWindow = anchorEdgeInContent - shift
                for (scale in listOf(0.8f, 0.9f, 1f)) {
                    val onScreen = pivot + (inWindow - pivot) * scale + shift
                    org.junit.Assert.assertEquals("fromTop=$fromTop reveal=$reveal scale=$scale", anchorEdgeInContent, onScreen, 1e-3f)
                }
            }
        }
    }

    @Test
    fun anInterruptedAnimationRunsOnlyItsRemainingShare() {
        assertEquals(300, AnchoredRevealMath.remainingDuration(300, current = 0f, target = 1f))
        assertEquals(75, AnchoredRevealMath.remainingDuration(300, current = 0.75f, target = 1f))
        assertEquals(150, AnchoredRevealMath.remainingDuration(250, current = 0.6f, target = 0f))
        assertEquals(0, AnchoredRevealMath.remainingDuration(250, current = 0f, target = 0f))
    }

    @Test
    fun panelContentAndRevealUseTheirTokens() {
        val open = AnchoredRevealMath.panelSpec(expanding = true, reduced = false, current = 0f)
        assertEquals(MotionTokens.Duration.MenuOpen, open.durationMillis)
        assertEquals(MotionTokens.Easing.MenuEnter, open.easing)
        val close = AnchoredRevealMath.panelSpec(expanding = false, reduced = false, current = 1f)
        assertEquals(MotionTokens.Duration.MenuClose, close.durationMillis)
        assertEquals(MotionTokens.Easing.MenuExit, close.easing)

        assertEquals(105, AnchoredRevealMath.contentSpec(expanding = true, reduced = false, current = 0f).durationMillis)
        assertEquals(88, AnchoredRevealMath.contentSpec(expanding = false, reduced = false, current = 1f).durationMillis)

        assertEquals(MotionTokens.Duration.MenuRevealOpen, AnchoredRevealMath.revealSpec(expanding = true, current = 0f).durationMillis)
        assertEquals(MotionTokens.Duration.MenuRevealClose, AnchoredRevealMath.revealSpec(expanding = false, current = 1f).durationMillis)
        assertEquals(MotionTokens.Easing.MenuStandard, AnchoredRevealMath.revealSpec(expanding = true, current = 0f).easing)
    }

    @Test
    fun reducedMotionIsAShortFade() {
        val open = AnchoredRevealMath.panelSpec(expanding = true, reduced = true, current = 0f)
        assertEquals(MotionTokens.ReducedDuration.MenuFade, open.durationMillis)
        val content = AnchoredRevealMath.contentSpec(expanding = false, reduced = true, current = 1f)
        assertEquals(MotionTokens.ReducedDuration.MenuFade, content.durationMillis)
        assertTrue(MotionTokens.ReducedDuration.MenuFade < MotionTokens.Duration.MenuClose)
    }

    @Test
    fun theDisclosureIndicatorOpensSnappierThanItCloses() {
        val open = AnchoredRevealMath.disclosureSpec(opening = true, reduced = false) as SpringSpec<Float>
        val close = AnchoredRevealMath.disclosureSpec(opening = false, reduced = false) as SpringSpec<Float>
        assertEquals(650f, open.stiffness)
        assertEquals(0.94f, open.dampingRatio)
        assertEquals(420f, close.stiffness)
        assertEquals(1f, close.dampingRatio)
        assertTrue(AnchoredRevealMath.disclosureSpec(opening = true, reduced = true) is SnapSpec<Float>)
    }
}
