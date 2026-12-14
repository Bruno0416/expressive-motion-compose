// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.benchmarks

import android.graphics.Point
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PACKAGE = "io.github.bruno0416.motion.playground"
private const val TIMEOUT_MS = 5_000L
private const val ITERATIONS = 5

/**
 * Frame timing of the playground demos. Each test opens one demo in the setup block (not measured)
 * and measures only the animation under test. Run on a physical device with
 * `./gradlew :benchmarks:connectedBenchmarkAndroidTest`; results land in
 * `benchmarks/build/outputs/connected_android_test_additional_output/`.
 *
 * The playground exposes test tags as resource ids (`demo-<Demo.name>`, `tile-<n>`, ...).
 */
@RunWith(AndroidJUnit4::class)
class MotionFrameTimingBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    private fun measureDemo(demo: String, measure: MacrobenchmarkScope.() -> Unit) = rule.measureRepeated(
        packageName = PACKAGE,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.DEFAULT,
        startupMode = StartupMode.WARM,
        iterations = ITERATIONS,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            openDemo(demo)
        },
        measureBlock = measure,
    )

    /** Shared element: a grid tile grows into the fullscreen view and back. */
    @Test
    fun hero() = measureDemo("ImageHero") {
        clickTag("tile-0")
        device.wait(Until.hasObject(By.res("viewer")), TIMEOUT_MS)
        device.pressBack()
        device.wait(Until.hasObject(By.res("tile-0")), TIMEOUT_MS)
        device.waitForIdle()
    }

    /** Shared bounds / container transform: a compact button morphs into a panel and back. */
    @Test
    fun sharedTransition() = measureDemo("ContainerTransform") {
        clickTag("compact")
        device.wait(Until.hasObject(By.res("expanded")), TIMEOUT_MS)
        device.pressBack()
        device.wait(Until.hasObject(By.res("compact")), TIMEOUT_MS)
        device.waitForIdle()
    }

    /** Selection: tab taps drive the pager and the stretching indicator. */
    @Test
    fun selection() = measureDemo("Tabs") {
        listOf("tab-3", "tab-0", "tab-2", "tab-1").forEach {
            clickTag(it)
            device.waitForIdle()
        }
    }

    /** Predictive back: one cancelled edge swipe (out and back), then one committed swipe. */
    @Test
    fun predictiveBack() = measureDemo("PredictiveBack") {
        clickTag("open-overlay")
        device.wait(Until.hasObject(By.res("overlay")), TIMEOUT_MS)
        val y = device.displayHeight / 2
        val far = device.displayWidth / 2
        device.swipe(arrayOf(Point(2, y), Point(far, y), Point(4, y)), 60) // cancel
        device.waitForIdle()
        device.swipe(2, y, far, y, 30) // commit
        device.wait(Until.gone(By.res("overlay")), TIMEOUT_MS)
        device.waitForIdle()
    }

    /** Shimmer: the shared clock sweeping the skeletons for a fixed time. */
    @Test
    fun shimmer() = measureDemo("Shimmer") {
        Thread.sleep(3_000)
    }

    /** Multiple simultaneous animations: list placement of every item after a shuffle. */
    @Test
    fun multipleAnimations() = measureDemo("AnimatedList") {
        repeat(3) {
            device.findObject(By.text("Shuffle"))?.click()
            device.waitForIdle()
        }
    }
}

private fun MacrobenchmarkScope.clickTag(tag: String) {
    val node: UiObject2 = device.wait(Until.findObject(By.res(tag)), TIMEOUT_MS)
        ?: error("No node with test tag '$tag'")
    node.click()
}

private fun MacrobenchmarkScope.openDemo(name: String) {
    val tag = "demo-$name"
    val list = device.wait(Until.findObject(By.res("demo-list")), TIMEOUT_MS)
        ?: error("Playground home list not found")
    var attempts = 0
    while (!device.hasObject(By.res(tag)) && attempts < 10) {
        list.scroll(Direction.DOWN, 0.8f)
        attempts++
    }
    clickTag(tag)
    device.waitForIdle()
}
