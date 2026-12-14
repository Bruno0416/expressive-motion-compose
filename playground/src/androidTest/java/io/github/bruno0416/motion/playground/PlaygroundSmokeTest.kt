// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import org.junit.Rule
import org.junit.Test

/** Opens every demo and returns to the home list: nothing may crash. */
class PlaygroundSmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<PlaygroundActivity>()

    @Test
    fun everyDemoOpensAndCloses() {
        Demo.entries.forEach { demo ->
            rule.onNode(hasScrollAction()).performScrollToNode(hasText(demo.title))
            rule.onNodeWithText(demo.title).performClick()
            rule.waitForIdle()
            rule.onNodeWithText("‹  ${demo.title}").performClick()
            rule.waitForIdle()
        }
    }
}
