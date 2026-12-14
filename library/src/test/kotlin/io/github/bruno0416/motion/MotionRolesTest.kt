// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.VectorConverter
import org.junit.Test

class MotionRolesTest {

    private val start = AnimationVector1D(0f)
    private val end = AnimationVector1D(1f)
    private val still = AnimationVector1D(0f)

    private fun vectorized(spec: FiniteAnimationSpec<Float>): VectorizedFiniteAnimationSpec<AnimationVector1D> =
        spec.vectorize(Float.VectorConverter)

    /** Time a unit change (0 to 1, at rest) takes to settle, as Compose computes it. */
    private fun settleMillis(spec: FiniteAnimationSpec<Float>): Long =
        vectorized(spec).getDurationNanos(start, end, still) / 1_000_000

    /** Lowest and highest value of a unit change, sampled every millisecond. */
    private fun range(spec: FiniteAnimationSpec<Float>): Pair<Float, Float> {
        val v = vectorized(spec)
        val duration = v.getDurationNanos(start, end, still)
        var min = Float.MAX_VALUE
        var max = -Float.MAX_VALUE
        var t = 0L
        while (t <= duration) {
            val value = v.getValueFromNanos(t, start, end, still).value
            min = minOf(min, value)
            max = maxOf(max, value)
            t += 1_000_000
        }
        return min to max
    }

    private fun spatial(role: MotionRole, reduced: Boolean = false) = MotionRoleSpec.of(role, reduced).spatial<Float>()

    private fun effects(role: MotionRole, reduced: Boolean = false) = MotionRoleSpec.of(role, reduced).effects<Float>()

    @Test
    fun effectsSpecsNeverOvershootInAnyRole() {
        MotionRole.entries.forEach { role ->
            listOf(false, true).forEach { reduced ->
                val spec = effects(role, reduced)
                val (min, max) = range(spec)
                assertTrue(min >= -1e-4f && max <= 1f + 1e-4f, "$role reduced=$reduced effects left 0..1: $min..$max")
                if (spec is SpringSpec) assertTrue(spec.dampingRatio >= 1f, "$role effects spring is underdamped")
            }
        }
    }

    @Test
    fun onlySpatialSpringsOvershootAndOnlyModerately() {
        MotionRole.entries.forEach { role ->
            val spec = MotionRoleSpec.of(role)
            val (_, max) = range(spec.spatial())
            if (spec.spatialOvershoots) {
                val damping = checkNotNull(spec.spatialDampingRatio)
                assertTrue(damping in 0.7f..0.85f, "$role damping $damping outside 0.7..0.85")
                assertTrue(max > 1f && max < 1.06f, "$role overshoot ${max - 1f}")
            } else {
                assertTrue(max <= 1f + 1e-4f, "$role spatial overshoots although declared not to: $max")
            }
        }
        assertFalse(MotionRoleSpec.of(MotionRole.Press).spatialOvershoots, "press must not bounce")
        assertTrue(MotionRoleSpec.of(MotionRole.Playful).spatialOvershoots, "playful overshoots")
    }

    @Test
    fun pressSettlesLikeATouchResponse() {
        val press = spatial(MotionRole.Press) as SpringSpec<Float>
        assertEquals(1f, press.dampingRatio, "press is critically damped")
        assertTrue(settleMillis(press) in 70L..120L, "press spatial ${settleMillis(press)} ms")
        assertTrue(settleMillis(effects(MotionRole.Press)) in 70L..120L, "press effects ${settleMillis(effects(MotionRole.Press))} ms")
    }

    @Test
    fun selectionIsAMicroInteraction() {
        listOf(spatial(MotionRole.Selection), effects(MotionRole.Selection)).forEach {
            assertTrue(settleMillis(it) in 150L..280L, "selection ${settleMillis(it)} ms")
        }
    }

    @Test
    fun spatialAndGestureMovesStayInTheNavigationRange() {
        listOf(MotionRole.Spatial, MotionRole.Gesture, MotionRole.Enter).forEach { role ->
            val millis = settleMillis(spatial(role))
            assertTrue(millis in 200L..350L, "$role spatial $millis ms")
        }
        assertTrue(settleMillis(spatial(MotionRole.Emphasized)) <= 400L, "emphasized ${settleMillis(spatial(MotionRole.Emphasized))} ms")
    }

    @Test
    fun enterAndExitUseEmphasizedCurvesAndExitIsShorter() {
        val enter = spatial(MotionRole.Enter) as TweenSpec<Float>
        val exit = spatial(MotionRole.Exit) as TweenSpec<Float>
        assertEquals(MotionTokens.Easing.EmphasizedDecelerate, enter.easing)
        assertEquals(MotionTokens.Easing.EmphasizedAccelerate, exit.easing)
        assertTrue(exit.durationMillis < enter.durationMillis, "exit ${exit.durationMillis} >= enter ${enter.durationMillis}")
        assertEquals(enter.durationMillis, MotionRoleSpec.of(MotionRole.Enter).spatialDurationMillis)
    }

    @Test
    fun reducedMotionSnapsSpatialAndShortensEffects() {
        MotionRole.entries.forEach { role ->
            val reduced = MotionRoleSpec.of(role, reducedMotion = true)
            assertTrue(reduced.spatial<Float>() is SnapSpec, "$role spatial does not snap")
            assertEquals(0L, settleMillis(reduced.spatial()), "$role")
            assertFalse(reduced.spatialOvershoots, "$role")
            assertEquals(null, reduced.spatialStiffness, "$role")
            val fade = reduced.effects<Float>() as TweenSpec<Float>
            assertEquals(MotionTokens.ReducedDuration.Short, fade.durationMillis, "$role")
            assertEquals(MotionTokens.ReducedDuration.Short, reduced.effectsDurationMillis, "$role")
        }
    }

    @Test
    fun specsAreCachedAndDescribeThemselves() {
        MotionRole.entries.forEach { role ->
            listOf(false, true).forEach { reduced ->
                val spec = MotionRoleSpec.of(role, reduced)
                assertTrue(spec === MotionRoleSpec.of(role, reduced), "$role not cached")
                assertEquals(role, spec.role)
                assertEquals(reduced, spec.reducedMotion)
                val spring = spec.spatial<Float>() as? SpringSpec
                if (spring != null) {
                    assertEquals(spring.stiffness, checkNotNull(spec.spatialStiffness), "$role")
                    assertEquals(spring.dampingRatio, checkNotNull(spec.spatialDampingRatio), "$role")
                }
                val effectsSpring = spec.effects<Float>() as? SpringSpec
                if (effectsSpring != null) assertEquals(effectsSpring.stiffness, checkNotNull(spec.effectsStiffness), "$role")
            }
        }
    }

    @Test
    fun roleItemMotionFadesWithoutOvershootAndPlacesWithTheRole() {
        val motion = MotionDefaults.itemMotion(reducedMotion = false, placement = MotionRole.Spatial)
        val placement = motion.placement as SpringSpec
        assertEquals(MotionTokens.Spring.SpatialStiffness, placement.stiffness)
        assertEquals(MotionTokens.Spring.SpatialDamping, placement.dampingRatio)
        listOf(motion.fadeIn, motion.fadeOut).forEach { fade ->
            val (min, max) = range(fade)
            assertTrue(min >= -1e-4f && max <= 1f + 1e-4f, "item fade left 0..1")
        }
        val reduced = MotionDefaults.itemMotion(reducedMotion = true, placement = MotionRole.Spatial)
        assertTrue(reduced.placement is SnapSpec, "reduced placement snaps")
    }
}
