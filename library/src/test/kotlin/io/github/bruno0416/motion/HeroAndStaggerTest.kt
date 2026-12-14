// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import org.junit.Test

class HeroAndStaggerTest {
    @Test
    fun heroPhasesChainFor150Plus200() {
        val p = MotionTransitions.searchHero().resolve(reducedMotion = false)
        assertFalse(p.crossfade)
        assertEquals(150, p.enterDelayMillis)
        assertEquals(200, p.enterDurationMillis)
        assertEquals(350, p.enterDelayMillis + p.enterDurationMillis)
        assertEquals(150, p.exitDurationMillis)
    }

    @Test
    fun imageHeroTotals400() {
        val p = MotionTransitions.wallpaperHero().resolve(false)
        assertEquals(400, p.enterDelayMillis + p.enterDurationMillis)
    }

    @Test
    fun reducedHeroIsA150msCrossfade() {
        listOf(
            MotionTransitions.searchHero(),
            MotionTransitions.wallpaperHero(),
            MotionTransitions.collectionHero(),
            MotionTransitions.containerHero(),
        ).forEach { spec ->
            val p = spec.resolve(true)
            assertTrue(p.crossfade)
            assertEquals(0, p.enterDelayMillis)
            assertEquals(150, p.enterDurationMillis)
            assertEquals(150, p.exitDurationMillis)
            assertEquals(1.0f, p.damping)
        }
    }

    @Test
    fun presetsKeepSpecDurations() {
        assertEquals(350, MotionTransitions.searchHero().openMillis)
        assertEquals(300, MotionTransitions.searchHero().closeMillis)
        assertEquals(400, MotionTransitions.collectionHero().openMillis)
        assertEquals(300, MotionTransitions.containerHero().openMillis)
    }

    @Test
    fun staggerSpreadsTheBudgetEvenlyAndEndsAtTheBudget() {
        val delays = (0 until 5).map { MotionStagger.delayMillis(it, 5) }
        assertEquals(listOf(0, 40, 80, 120, 160), delays)
        assertEquals(160, MotionStagger.delayMillis(9, 10))
        assertTrue(delays.zipWithNext().all { (a, b) -> a <= b })
    }

    @Test
    fun staggerEdgeCases() {
        assertEquals(0, MotionStagger.delayMillis(0, 1))
        assertEquals(0, MotionStagger.delayMillis(3, 0))
        assertEquals(160, MotionStagger.delayMillis(99, 4))
        assertEquals(0, MotionStagger.delayMillis(-3, 4))
        assertEquals(80, MotionStagger.delayMillis(1, 3, budgetMillis = 160))
    }

    @Test
    fun staggerIsZeroUnderReducedMotion() {
        (0 until 6).forEach { assertEquals(0, MotionStagger.delayMillis(it, 6, reducedMotion = true)) }
    }

    @Test
    fun fadeThroughSplitsTheMediumDuration() {
        assertEquals(90, MotionNavigation.OutgoingFadeMillis)
        assertEquals(210, MotionNavigation.IncomingFadeMillis)
        assertEquals(MotionTokens.Duration.Medium, MotionNavigation.OutgoingFadeMillis + MotionNavigation.IncomingFadeMillis)
    }
}
