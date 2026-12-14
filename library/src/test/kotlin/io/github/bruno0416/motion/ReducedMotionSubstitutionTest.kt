// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import org.junit.Test

/** Under reduced motion every helper substitutes a shorter, non-overshooting spec. */
class ReducedMotionSubstitutionTest {
    private val crossfadeEnter = fadeIn(tween(MotionTokens.ReducedDuration.Medium))
    private val crossfadeExit = fadeOut(tween(MotionTokens.ReducedDuration.Medium))

    @Test
    fun everyNavigationTransitionBecomesTheReducedCrossfade() {
        val reduced = listOf(
            MotionNavigation.fadeThrough(reducedMotion = true),
            MotionNavigation.sharedAxisX(forward = true, reducedMotion = true),
            MotionNavigation.sharedAxisY(forward = false, reducedMotion = true),
            MotionNavigation.sharedAxisZ(forward = true, reducedMotion = true),
            MotionNavigation.predictivePop(reducedMotion = true),
        )
        reduced.forEach {
            assertEquals(crossfadeEnter, it.targetContentEnter)
            assertEquals(crossfadeExit, it.initialContentExit)
        }
    }

    @Test
    fun fullMotionNavigationIsNotTheCrossfade() {
        val full = MotionNavigation.sharedAxisX(forward = true, reducedMotion = false)
        assertFalse(full.targetContentEnter == crossfadeEnter)
    }

    @Test
    fun reducedItemMotionIsCriticallyDampedAndShort() {
        val m = MotionDefaults.itemMotion(reducedMotion = true)
        val placement = m.placement as SpringSpec
        assertEquals(MotionTokens.Spring.ReducedDamping, placement.dampingRatio)
        assertTrue(placement.stiffness >= MotionTokens.Spring.ReducedMinStiffness)
        assertEquals(MotionTokens.ReducedDuration.Short, (m.fadeIn as TweenSpec).durationMillis)
        assertEquals(MotionTokens.ReducedDuration.Short, (m.fadeOut as TweenSpec).durationMillis)
    }

    @Test
    fun reducedSpecsAreNeverLongerThanTheirNormalCounterparts() {
        MotionPreset.entries.forEach { preset ->
            val normal = MotionSpec.of(preset, reducedMotion = false)
            val reduced = MotionSpec.of(preset, reducedMotion = true)
            assertTrue(reduced.effectsDurationMillis <= normal.effectsDurationMillis, "$preset effects")
            val n = normal.spatialDurationMillis
            val r = reduced.spatialDurationMillis
            if (n != null && r != null) assertTrue(r <= n, "$preset spatial")
            val ns = normal.spatialStiffness
            val rs = reduced.spatialStiffness
            if (ns != null && rs != null) assertTrue(rs >= ns, "$preset stiffness")
        }
    }

    @Test
    fun reducedSelectionIndicatorDoesNotStretchOrOvershoot() {
        assertEquals(0f, SelectionMotion.stretch(reducedMotion = true))
        assertEquals(1f, (SelectionMotion.indicatorSpec(reducedMotion = true) as SpringSpec).dampingRatio)
    }
}
