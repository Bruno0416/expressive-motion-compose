// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.up
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MotionInstrumentedTest {
    @get:Rule
    val rule = createComposeRule()

    private var detail by mutableStateOf(false)

    @Composable
    private fun Harness(keyGrid: String = "img", keyDetail: String = "img") {
        MotionSharedLayout(Modifier.fillMaxSize()) {
            AnimatedContent(detail, label = "hero") { showDetail ->
                ProvideHeroVisibility(this) {
                    if (!showDetail) {
                        Box(Modifier.fillMaxSize().testTag("grid")) {
                            Box(
                                Modifier
                                    .size(80.dp)
                                    .heroElement(keyGrid, cornerRadius = 12.dp, counterpartCornerRadius = 0.dp)
                                    .background(Color.Red)
                                    .testTag("heroImage"),
                            )
                        }
                    } else {
                        Box(Modifier.fillMaxSize().testTag("detail")) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .heroElement(keyDetail, cornerRadius = 0.dp, counterpartCornerRadius = 12.dp)
                                    .background(Color.Blue)
                                    .testTag("heroImage"),
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun heroCompletesAndLeavesNoDuplicateAfterBack() {
        detail = false
        rule.setContent { Harness() }
        rule.onAllNodesWithTag("heroImage").assertCountEquals(1)

        rule.runOnIdle { detail = true }
        rule.waitForIdle()
        rule.onNodeWithTag("detail").assertIsDisplayed()
        rule.onAllNodesWithTag("heroImage").assertCountEquals(1)
        rule.onAllNodesWithTag("grid").assertCountEquals(0)

        rule.runOnIdle { detail = false }
        rule.waitForIdle()
        rule.onNodeWithTag("grid").assertIsDisplayed()
        rule.onAllNodesWithTag("heroImage").assertCountEquals(1)
        rule.onAllNodesWithTag("detail").assertCountEquals(0)
    }

    @Test
    fun interruptingTheHeroMidFlightReversesWithoutCrash() {
        detail = false
        rule.setContent { Harness() }
        rule.mainClock.autoAdvance = false

        rule.runOnIdle { detail = true }
        rule.mainClock.advanceTimeBy(120)
        // Back while the hero is in flight, then forward again, then back again: rapid navigation.
        rule.runOnIdle { detail = false }
        rule.mainClock.advanceTimeBy(60)
        rule.runOnIdle { detail = true }
        rule.mainClock.advanceTimeBy(40)
        rule.runOnIdle { detail = false }

        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithTag("grid").assertIsDisplayed()
        rule.onAllNodesWithTag("heroImage").assertCountEquals(1)
        rule.onAllNodesWithTag("detail").assertCountEquals(0)
    }

    @Test
    fun missingCounterpartDoesNotLeaveAnOrphan() {
        detail = false
        rule.setContent { Harness(keyGrid = "a", keyDetail = "b") }
        rule.runOnIdle { detail = true }
        rule.waitForIdle()
        rule.onAllNodesWithTag("heroImage").assertCountEquals(1)
        rule.onNodeWithTag("detail").assertIsDisplayed()
        rule.runOnIdle { detail = false }
        rule.waitForIdle()
        rule.onAllNodesWithTag("heroImage").assertCountEquals(1)
        rule.onNodeWithTag("grid").assertIsDisplayed()
    }

    @Test
    fun heroModifiersAreHarmlessWithoutSharedLayout() {
        rule.setContent {
            Box(Modifier.size(50.dp).heroElement("x", cornerRadius = 8.dp).heroBounds("y").testTag("plain"))
        }
        rule.onNodeWithTag("plain").assertIsDisplayed()
    }

    @Test
    fun pressFeedbackReactsOnDown() {
        val events = mutableListOf<Boolean>()
        rule.setContent {
            Box(
                Modifier
                    .size(100.dp)
                    .pressFeedback(onPressedChange = { events += it })
                    .background(Color.Gray)
                    .testTag("press"),
            )
        }
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("press").performTouchInput { down(center) }
        // No clock advance: the state must already reflect the touch.
        assertEquals(listOf(true), events)
        rule.onNodeWithTag("press").performTouchInput { up() }
        assertEquals(listOf(true, false), events)
    }

    private fun shimmerBox(reduced: Boolean) {
        // Infinite animations are cancelled by the test policy while the clock auto-advances, so the
        // clock must be paused before the first composition.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides reduced) {
                Box(Modifier.size(100.dp).background(Color.Black).shimmer(highlight = Color.White).testTag("shimmer"))
            }
        }
    }

    private fun brightestChannel(): Int {
        val bitmap = rule.onNodeWithTag("shimmer").captureToImage().asAndroidBitmap()
        var max = 0
        for (x in 0 until bitmap.width step 4) {
            for (y in 0 until bitmap.height step 4) {
                max = maxOf(max, android.graphics.Color.red(bitmap.getPixel(x, y)))
            }
        }
        return max
    }

    @Test
    fun shimmerIsDisabledUnderReducedMotion() {
        shimmerBox(reduced = true)
        var brightest = 0
        repeat(6) {
            rule.mainClock.advanceTimeBy(250)
            brightest = maxOf(brightest, brightestChannel())
        }
        assertEquals("reduced motion must draw no shimmer", 0, brightest)
    }

    @Test
    fun shimmerDrawsWhenMotionIsAllowed() {
        shimmerBox(reduced = false)
        var brightest = 0
        repeat(6) {
            rule.mainClock.advanceTimeBy(250)
            brightest = maxOf(brightest, brightestChannel())
        }
        assertTrue("shimmer should lighten some pixels, got $brightest", brightest > 0)
    }

    @Test
    fun shimmerStopsWhenNotVisible() {
        var visible by mutableStateOf(true)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides false) {
                Box(Modifier.size(100.dp).background(Color.Black).shimmer(highlight = Color.White, visible = visible).testTag("shimmer"))
            }
        }
        rule.runOnIdle { visible = false }
        rule.mainClock.advanceTimeBy(400)
        assertFalse(brightestChannel() > 0)
    }
}
