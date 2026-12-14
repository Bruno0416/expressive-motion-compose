// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import org.junit.Assert.assertEquals as assertNear
import org.junit.Test

/**
 * The decision behind the "held back gesture without progress" fallback of
 * [rememberViewerTransitionProgress]: behaviour-based only, no device detection.
 */
class GestureProgressFallbackTest {

    @Test
    fun aHeldGestureWithOnlyZeroProgressPeeksAfterTheTimeout() {
        val f = GestureProgressFallback()
        assertFalse(f.onProgress(0f, visualValue = 0f), "zero progress is not real progress")
        assertTrue(f.shouldPeek(gestureHeld = true))
    }

    @Test
    fun aGestureThatEndedBeforeTheTimeoutPlaysNoPeek() {
        val f = GestureProgressFallback()
        f.onProgress(0f, 0f)
        assertFalse(f.shouldPeek(gestureHeld = false))
    }

    @Test
    fun realProgressBeforeTheTimeoutCancelsThePeek() {
        val f = GestureProgressFallback()
        assertTrue(f.onProgress(0.05f, 0f), "first positive progress cancels the pending peek")
        assertFalse(f.shouldPeek(gestureHeld = true))
        assertEquals(0.4f, f.visualTarget(0.4f), "without a peek the finger is followed 1:1")
    }

    @Test
    fun onlyTheFirstPositiveProgressIsReported() {
        val f = GestureProgressFallback()
        assertTrue(f.onProgress(0.1f, 0f))
        assertFalse(f.onProgress(0.2f, 0.1f))
        assertFalse(f.onProgress(0f, 0.2f))
    }

    @Test
    fun progressArrivingAfterAPeekTakesOverWithoutAJump() {
        val f = GestureProgressFallback()
        f.onProgress(0f, 0f)
        assertTrue(f.shouldPeek(gestureHeld = true))
        f.markPeeked()
        val onScreen = MotionTokens.Transition.GesturePeekProgress
        assertTrue(f.onProgress(0.01f, visualValue = onScreen))
        // Starts from the peeked value, reaches 1 with the finger, and keeps full control in between.
        assertNear(onScreen, f.visualTarget(0f), 1e-6f)
        assertNear(1f, f.visualTarget(1f), 1e-6f)
        assertNear(onScreen + (1f - onScreen) * 0.5f, f.visualTarget(0.5f), 1e-6f)
        assertFalse(isProgressJump(f.visualTarget(0.01f), onScreen), "handoff must not jump")
    }

    @Test
    fun resetStartsTheNextGestureFresh() {
        val f = GestureProgressFallback()
        f.onProgress(0f, 0f)
        f.markPeeked()
        f.onProgress(0.3f, 0.33f)
        f.reset()
        assertFalse(f.sawProgress)
        assertFalse(f.peeked)
        assertTrue(f.shouldPeek(gestureHeld = true))
        assertEquals(0.5f, f.visualTarget(0.5f))
    }

    @Test
    fun jumpsAreTellingApartFingerMovementFromPlatformDrops() {
        assertFalse(isProgressJump(0.30f, 0.25f), "finger movement is snapped")
        assertFalse(isProgressJump(0.25f, 0.35f), "a small step back is snapped too")
        assertTrue(isProgressJump(0f, 0.6f), "a drop to 0 is animated like a cancel")
        assertTrue(isProgressJump(0.9f, 0.5f))
    }
}
