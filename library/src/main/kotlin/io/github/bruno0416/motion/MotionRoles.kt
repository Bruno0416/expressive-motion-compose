// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Easing as AnimationEasing

/**
 * What an animation *means*, as opposed to how it moves ([MotionPreset]). Pick the role from the
 * reason the value changes, then take the [MotionRoleSpec.spatial] spec for movement, size, scale and
 * corners, or the [MotionRoleSpec.effects] spec for alpha, colour and progress.
 *
 * | Role | Spatial (offset, scale, size, corner) | Effects (alpha, colour, progress) | Use for |
 * |---|---|---|---|
 * | [Press] | spring 4000 / 1.0 (~105 ms) | spring 3800 / 1.0 (~110 ms) | touch-down and release of cards, tiles, buttons, chips |
 * | [Selection] | spring 700 / 0.75 (~250 ms) | spring 1600 / 1.0 (~165 ms) | a control changing state: chips, segments, tabs, switches |
 * | [Enter] | tween 300 ms, emphasized decelerate | tween 150 ms, standard decelerate | content appearing: sheets, notices, bars |
 * | [Exit] | tween 200 ms, emphasized accelerate | tween 150 ms, standard accelerate | content leaving |
 * | [Spatial] | spring 500 / 0.85 (~275 ms) | spring 1600 / 1.0 (~165 ms) | layout moves: list placement, expand/collapse, navigation-scale movement |
 * | [Emphasized] | spring 350 / 0.8 (~340 ms) | spring 800 / 1.0 (~235 ms) | large, important surfaces |
 * | [Playful] | spring 500 / 0.7 (~315 ms) | spring 1600 / 1.0 (~165 ms) | celebratory feedback (a pop, a like) |
 * | [Gesture] | spring 800 / 0.85 (~220 ms) | spring 1600 / 1.0 (~165 ms) | settling a value a finger let go of |
 *
 * Springs are stiffness / damping ratio; the times are how long a unit change takes to settle.
 * Only spatial specs may overshoot, and only moderately (damping 0.7 to 0.85); every effects spec is
 * a critically damped spring or a tween whose easing stays within 0..1, so alpha, colour and progress
 * never leave their range. Under reduced motion ([isReducedMotion]) every spatial spec snaps and
 * every effects spec becomes a short fade of [MotionTokens.ReducedDuration.Short]; when the system
 * animator duration scale is 0, Compose additionally finishes those fades at once.
 */
public enum class MotionRole {
    /** Touch feedback: immediate, critically damped, never bounces. */
    Press,

    /** A control changing its selected state: quick, with a small spatial overshoot. */
    Selection,

    /** An element entering the screen: emphasized decelerate curve. */
    Enter,

    /** An element leaving the screen: emphasized accelerate curve, shorter than [Enter]. */
    Exit,

    /** Layout and screen-scale movement: a barely visible overshoot. */
    Spatial,

    /** Large, important surfaces: slower, with a soft overshoot. */
    Emphasized,

    /** Celebratory feedback: the most visible overshoot of all roles. */
    Playful,

    /** Settling a value after the finger lets go: velocity-friendly spring. */
    Gesture,
}

/** A curve that may overshoot: only usable for spatial values. */
private sealed interface SpatialCurve

private class SpatialSpring(val stiffness: Float, val damping: Float) : SpatialCurve

private class SpatialTween(val durationMillis: Int, val easing: AnimationEasing) : SpatialCurve

/**
 * A curve that never overshoots: a critically damped spring (the damping ratio is not a parameter)
 * or a tween whose easing output stays within 0..1. Effects specs can only be built from these.
 */
private sealed interface EffectsCurve

private class CriticallyDampedSpring(val stiffness: Float) : EffectsCurve

private class EffectsTween(val durationMillis: Int, val easing: AnimationEasing) : EffectsCurve

private class RoleDefinition(val spatial: SpatialCurve, val effects: EffectsCurve)

private val roleDefinitions: Map<MotionRole, RoleDefinition> = with(MotionTokens.Spring) {
    val defaultEffects = CriticallyDampedSpring(SnappyStiffness)
    mapOf(
        MotionRole.Press to RoleDefinition(
            SpatialSpring(PressStiffness, PressDamping),
            CriticallyDampedSpring(PressEffectsStiffness),
        ),
        MotionRole.Selection to RoleDefinition(SpatialSpring(ExpressiveStiffness, ExpressiveDamping), defaultEffects),
        MotionRole.Enter to RoleDefinition(
            SpatialTween(MotionTokens.Duration.Medium, MotionTokens.Easing.EmphasizedDecelerate),
            EffectsTween(MotionTokens.Duration.Short, MotionTokens.Easing.StandardDecelerate),
        ),
        MotionRole.Exit to RoleDefinition(
            SpatialTween(MotionTokens.Duration.Exit, MotionTokens.Easing.EmphasizedAccelerate),
            EffectsTween(MotionTokens.Duration.Short, MotionTokens.Easing.StandardAccelerate),
        ),
        MotionRole.Spatial to RoleDefinition(SpatialSpring(SpatialStiffness, SpatialDamping), defaultEffects),
        MotionRole.Emphasized to RoleDefinition(
            SpatialSpring(EmphasizedStiffness, EmphasizedDamping),
            CriticallyDampedSpring(EmphasizedEffectsStiffness),
        ),
        MotionRole.Playful to RoleDefinition(SpatialSpring(PlayfulStiffness, PlayfulDamping), defaultEffects),
        MotionRole.Gesture to RoleDefinition(SpatialSpring(GestureStiffness, GestureDamping), defaultEffects),
    )
}

/**
 * The resolved animation specs of one [MotionRole], normal or reduced. Obtain it with
 * [MotionRoleSpec.of] or, inside composition, [rememberMotionRole]. Instances are cached and
 * immutable, so passing them around allocates nothing.
 *
 * The split mirrors Material's spatial/effects springs: [spatial] is for values whose overshoot is
 * harmless (offset, scale, size, corner radius) and [effects] for values that must stay in range
 * (alpha, colour, progress). Never animate alpha, colour or progress with [spatial].
 */
@Immutable
public class MotionRoleSpec private constructor(
    /** The role these specs belong to. */
    public val role: MotionRole,
    /** Whether this is the reduced-motion variant (spatial snaps, effects fade briefly). */
    public val reducedMotion: Boolean,
) {
    private val definition = roleDefinitions.getValue(role)

    /** Stiffness of the spatial spring, or `null` when it is a tween or reduced motion snaps it. */
    public val spatialStiffness: Float?
        get() = if (reducedMotion) null else (definition.spatial as? SpatialSpring)?.stiffness

    /** Damping ratio of the spatial spring, or `null` when it is a tween or reduced motion snaps it. */
    public val spatialDampingRatio: Float?
        get() = if (reducedMotion) null else (definition.spatial as? SpatialSpring)?.damping

    /** Duration of the spatial tween in milliseconds, `0` under reduced motion, `null` for a spring. */
    public val spatialDurationMillis: Int?
        get() = if (reducedMotion) 0 else (definition.spatial as? SpatialTween)?.durationMillis

    /**
     * Whether the spatial spec can overshoot its target (a spring with a damping ratio below 1).
     * Always `false` under reduced motion.
     */
    public val spatialOvershoots: Boolean
        get() = (spatialDampingRatio ?: 1f) < 1f

    /** Stiffness of the critically damped effects spring, or `null` when the effects spec is a tween. */
    public val effectsStiffness: Float?
        get() = if (reducedMotion) null else (definition.effects as? CriticallyDampedSpring)?.stiffness

    /** Duration of the effects tween in milliseconds, or `null` when the effects spec is a spring. */
    public val effectsDurationMillis: Int?
        get() = if (reducedMotion) {
            MotionTokens.ReducedDuration.Short
        } else {
            (definition.effects as? EffectsTween)?.durationMillis
        }

    /**
     * Spec for spatial values only: offset, scale, size, corner radius. It may overshoot moderately
     * (see [spatialOvershoots]). [visibilityThreshold] lets integer-based types (offsets, sizes)
     * settle at a pixel. Snaps under reduced motion.
     */
    public fun <T> spatial(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        if (reducedMotion) return snap()
        return when (val curve = definition.spatial) {
            is SpatialSpring -> spring(curve.damping, curve.stiffness, visibilityThreshold)
            is SpatialTween -> tween(curve.durationMillis, easing = curve.easing)
        }
    }

    /**
     * Spec for effect values: alpha, colour, progress, anything that must stay between its start
     * and target. Never overshoots, in every role. Under reduced motion it is a fade of
     * [MotionTokens.ReducedDuration.Short] with the standard easing.
     */
    public fun <T> effects(): FiniteAnimationSpec<T> {
        if (reducedMotion) return tween(MotionTokens.ReducedDuration.Short, easing = MotionTokens.Easing.Standard)
        return when (val curve = definition.effects) {
            is CriticallyDampedSpring -> spring(dampingRatio = 1f, stiffness = curve.stiffness)
            is EffectsTween -> tween(curve.durationMillis, easing = curve.easing)
        }
    }

    public companion object {
        private val normal = MotionRole.entries.associateWith { MotionRoleSpec(it, false) }
        private val reduced = MotionRole.entries.associateWith { MotionRoleSpec(it, true) }

        /** Returns the cached [MotionRoleSpec] for [role] and [reducedMotion]. */
        public fun of(role: MotionRole, reducedMotion: Boolean = false): MotionRoleSpec =
            (if (reducedMotion) reduced else normal).getValue(role)
    }
}

/** The [MotionRoleSpec] of [role] for the current reduced-motion decision ([isReducedMotion]). */
@Composable
public fun rememberMotionRole(role: MotionRole): MotionRoleSpec {
    val reduced = isReducedMotion()
    return remember(role, reduced) { MotionRoleSpec.of(role, reduced) }
}
