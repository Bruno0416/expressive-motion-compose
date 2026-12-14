// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import org.junit.Test

class MotionSpecTest {
    private fun spring(spec: MotionSpec) = spec.spatial<Float>() as SpringSpec<Float>

    private fun tween(spec: androidx.compose.animation.core.FiniteAnimationSpec<Float>) = spec as TweenSpec<Float>

    @Test
    fun tokensEqualTheSpecificationTable() {
        assertEquals(listOf(50, 150, 300, 450, 600), with(MotionTokens.Duration) { listOf(Instant, Short, Medium, Long, Extended) })
        assertEquals(listOf(0, 100, 150, 200, 200), with(MotionTokens.ReducedDuration) { listOf(Instant, Short, Medium, Long, Extended) })
        assertEquals(350, MotionTokens.Transition.SearchHeroOpen)
        assertEquals(300, MotionTokens.Transition.SearchHeroClose)
        assertEquals(400, MotionTokens.Transition.WallpaperHero)
        assertEquals(160, MotionTokens.Transition.ContentStagger)
        assertEquals(1400, MotionTokens.Transition.ShimmerCycle)
        assertEquals(150, MotionTokens.Transition.ReducedHero)
        assertEquals(150 + 200, MotionTokens.Transition.HeroPhaseOne + MotionTokens.Transition.HeroPhaseTwo)
        with(MotionTokens.Spring) {
            assertEquals(1400f to 0.9f, ResponsiveStiffness to ResponsiveDamping)
            assertEquals(380f to 0.9f, GentleStiffness to GentleDamping)
            assertEquals(700f to 0.75f, ExpressiveStiffness to ExpressiveDamping)
            assertEquals(1600f to 1.0f, SnappyStiffness to SnappyDamping)
            assertEquals(1.0f, ReducedDamping)
        }
        assertEquals(0.9f, MotionTokens.Scale.PredictiveBack)
        assertEquals(28f, MotionTokens.PredictiveBackCornerDp)
    }

    @Test
    fun springPresetsResolveToTheSpecifiedSprings() {
        val expected = mapOf(
            MotionPreset.Expressive to (700f to 0.75f),
            MotionPreset.Smooth to (1400f to 0.9f),
            MotionPreset.Gentle to (380f to 0.9f),
            MotionPreset.Snappy to (1600f to 1.0f),
        )
        expected.forEach { (preset, params) ->
            val s = spring(MotionSpec.of(preset))
            assertEquals(params.first, s.stiffness, "$preset stiffness")
            assertEquals(params.second, s.dampingRatio, "$preset damping")
        }
    }

    @Test
    fun durationPresetsResolveToTokens() {
        val expected = mapOf(
            MotionPreset.Emphasized to MotionTokens.Duration.Long,
            MotionPreset.Standard to MotionTokens.Duration.Medium,
            MotionPreset.Subtle to MotionTokens.Duration.Short,
        )
        expected.forEach { (preset, millis) ->
            val spec = MotionSpec.of(preset)
            assertEquals(millis, tween(spec.spatial()).durationMillis, "$preset")
            assertEquals(millis, spec.spatialDurationMillis)
        }
        assertEquals(MotionTokens.Easing.Emphasized, tween(MotionSpec.of(MotionPreset.Emphasized).spatial()).easing)
    }

    @Test
    fun everyPresetHasSpatialAndEffectsSpecs() {
        MotionPreset.entries.forEach { preset ->
            listOf(false, true).forEach { reduced ->
                val spec = MotionSpec.of(preset, reduced)
                assertTrue(spec.spatial<Float>().let { it is SpringSpec<*> || it is TweenSpec<*> })
                assertTrue(tween(spec.effects()).durationMillis > 0 || reduced)
            }
        }
    }

    @Test
    fun reducedSpringsAreCriticallyDampedAndAtLeastResponsiveStiffness() {
        listOf(MotionPreset.Expressive, MotionPreset.Smooth, MotionPreset.Gentle, MotionPreset.Snappy).forEach { preset ->
            val s = spring(MotionSpec.of(preset, reducedMotion = true))
            assertEquals(1.0f, s.dampingRatio, "$preset")
            assertTrue(s.stiffness >= 1400f, "$preset stiffness ${s.stiffness}")
        }
        assertEquals(1600f, spring(MotionSpec.of(MotionPreset.Snappy, true)).stiffness)
        assertEquals(1400f, spring(MotionSpec.of(MotionPreset.Gentle, true)).stiffness)
    }

    @Test
    fun reducedDurationsUseTheReducedColumn() {
        assertEquals(200, tween(MotionSpec.of(MotionPreset.Emphasized, true).spatial()).durationMillis)
        assertEquals(150, tween(MotionSpec.of(MotionPreset.Standard, true).spatial()).durationMillis)
        assertEquals(100, tween(MotionSpec.of(MotionPreset.Subtle, true).spatial()).durationMillis)
        assertEquals(100, tween(MotionSpec.of(MotionPreset.Smooth, true).effects()).durationMillis)
        assertEquals(150, tween(MotionSpec.of(MotionPreset.Gentle, true).effects()).durationMillis)
    }

    @Test
    fun effectsNeverOvershoot() {
        MotionPreset.entries.forEach { assertTrue(MotionSpec.of(it).effects<Float>() is TweenSpec<*>) }
    }

    @Test
    fun specsAreCached() {
        assertTrue(MotionSpec.of(MotionPreset.Gentle) === MotionSpec.of(MotionPreset.Gentle))
        assertFalse(MotionSpec.of(MotionPreset.Gentle) === MotionSpec.of(MotionPreset.Gentle, true))
    }

    @Test
    fun schemeDefaultsToSmoothAndResolvesDefaultPreset() {
        val scheme = MotionScheme()
        assertEquals(MotionPreset.Smooth, scheme.defaultPreset)
        assertEquals(MotionPreset.Smooth, scheme.spec().preset)
        assertEquals(MotionPreset.Snappy, MotionScheme(MotionPreset.Snappy).spec().preset)
        assertTrue(scheme.spec(reducedMotion = true).reducedMotion)
    }

    @Test
    fun reducedMotionIsTheAnimatorScaleZero() {
        assertTrue(isReducedMotionScale(0f))
        assertFalse(isReducedMotionScale(1f))
        assertFalse(isReducedMotionScale(0.5f))
        assertFalse(isReducedMotionScale(10f))
    }
}
