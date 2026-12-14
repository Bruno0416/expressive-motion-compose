// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Easing as AnimationEasing

/**
 * Named motion intents. Every preset yields a *spatial* spec (movement, size, shape) and an *effects*
 * spec (alpha, colour, scale of content) through [MotionSpec].
 *
 * | Preset | Spatial | Effects | Use for |
 * |---|---|---|---|
 * | [Expressive] | spring 700 / 0.75 | tween 300 ms, standard | playful feedback with a small overshoot |
 * | [Smooth] | spring 1400 / 0.9 | tween 150 ms, standard | default for most UI |
 * | [Gentle] | spring 380 / 0.9 | tween 300 ms, standard | large, calm movement |
 * | [Snappy] | spring 1600 / 1.0 | tween 150 ms, standard | immediate, no overshoot |
 * | [Emphasized] | tween 450 ms, emphasized | tween 300 ms, standard | entrances of large surfaces |
 * | [Standard] | tween 300 ms, standard | tween 150 ms, standard | duration-based default |
 * | [Subtle] | tween 150 ms, standard | tween 150 ms, standard | small, quiet changes |
 *
 * Under reduced motion springs become critically damped (no overshoot) and durations use
 * [MotionTokens.ReducedDuration].
 */
public enum class MotionPreset {
    /** Playful spring with a small overshoot. */
    Expressive,

    /** Responsive spring, the default. */
    Smooth,

    /** Soft spring for large movement. */
    Gentle,

    /** Fast, critically damped spring. */
    Snappy,

    /** Duration-based, emphasized easing. */
    Emphasized,

    /** Duration-based, standard easing. */
    Standard,

    /** Short and quiet. */
    Subtle,
}

/** Which duration token a tween takes, so the reduced variant can be resolved from the same table. */
private enum class DurationToken(val normal: Int, val reduced: Int) {
    Short(MotionTokens.Duration.Short, MotionTokens.ReducedDuration.Short),
    Medium(MotionTokens.Duration.Medium, MotionTokens.ReducedDuration.Medium),
    Long(MotionTokens.Duration.Long, MotionTokens.ReducedDuration.Long),
}

private class SpringParams(val stiffness: Float, val damping: Float)

private class TweenParams(val duration: DurationToken, val easing: AnimationEasing)

private class PresetDefinition(
    val spatialSpring: SpringParams?,
    val spatialTween: TweenParams?,
    val effects: TweenParams,
)

private val standardEffects = { d: DurationToken -> TweenParams(d, MotionTokens.Easing.Standard) }

private val definitions: Map<MotionPreset, PresetDefinition> = mapOf(
    MotionPreset.Expressive to PresetDefinition(
        SpringParams(MotionTokens.Spring.ExpressiveStiffness, MotionTokens.Spring.ExpressiveDamping),
        null,
        standardEffects(DurationToken.Medium),
    ),
    MotionPreset.Smooth to PresetDefinition(
        SpringParams(MotionTokens.Spring.ResponsiveStiffness, MotionTokens.Spring.ResponsiveDamping),
        null,
        standardEffects(DurationToken.Short),
    ),
    MotionPreset.Gentle to PresetDefinition(
        SpringParams(MotionTokens.Spring.GentleStiffness, MotionTokens.Spring.GentleDamping),
        null,
        standardEffects(DurationToken.Medium),
    ),
    MotionPreset.Snappy to PresetDefinition(
        SpringParams(MotionTokens.Spring.SnappyStiffness, MotionTokens.Spring.SnappyDamping),
        null,
        standardEffects(DurationToken.Short),
    ),
    MotionPreset.Emphasized to PresetDefinition(
        null,
        TweenParams(DurationToken.Long, MotionTokens.Easing.Emphasized),
        standardEffects(DurationToken.Medium),
    ),
    MotionPreset.Standard to PresetDefinition(
        null,
        TweenParams(DurationToken.Medium, MotionTokens.Easing.Standard),
        standardEffects(DurationToken.Short),
    ),
    MotionPreset.Subtle to PresetDefinition(
        null,
        TweenParams(DurationToken.Short, MotionTokens.Easing.Standard),
        standardEffects(DurationToken.Short),
    ),
)

/**
 * The resolved animation specs of one [MotionPreset], either normal or reduced.
 *
 * Obtain it with [MotionScheme.spec] or, inside composition, [rememberMotionSpec]. Instances are cached
 * and immutable.
 */
@Immutable
public class MotionSpec private constructor(
    /** The preset these specs belong to. */
    public val preset: MotionPreset,
    /** Whether this is the reduced-motion variant. */
    public val reducedMotion: Boolean,
) {
    private val definition = definitions.getValue(preset)

    /**
     * Spring stiffness of the spatial spec, or `null` when the preset is duration based. Under reduced
     * motion it is at least [MotionTokens.Spring.ReducedMinStiffness] (the soft springs get stiffer).
     */
    public val spatialStiffness: Float?
        get() = definition.spatialSpring?.let {
            if (reducedMotion) maxOf(it.stiffness, MotionTokens.Spring.ReducedMinStiffness) else it.stiffness
        }

    /**
     * Damping ratio of the spatial spring, or `null` when the preset is duration based. Always
     * [MotionTokens.Spring.ReducedDamping] under reduced motion.
     */
    public val spatialDamping: Float?
        get() = definition.spatialSpring?.let { if (reducedMotion) MotionTokens.Spring.ReducedDamping else it.damping }

    /** Duration in milliseconds of the spatial tween, or `null` when the preset is spring based. */
    public val spatialDurationMillis: Int?
        get() = definition.spatialTween?.let { if (reducedMotion) it.duration.reduced else it.duration.normal }

    /** Duration in milliseconds of the effects tween. */
    public val effectsDurationMillis: Int
        get() = definition.effects.let { if (reducedMotion) it.duration.reduced else it.duration.normal }

    /**
     * Spec for movement, size and shape. [visibilityThreshold] lets integer-based types (offsets,
     * sizes) settle at a pixel instead of a fraction.
     */
    public fun <T> spatial(visibilityThreshold: T? = null): FiniteAnimationSpec<T> {
        val springParams = definition.spatialSpring
        if (springParams != null) {
            return spring(
                dampingRatio = spatialDamping ?: springParams.damping,
                stiffness = spatialStiffness ?: springParams.stiffness,
                visibilityThreshold = visibilityThreshold,
            )
        }
        val tweenParams = checkNotNull(definition.spatialTween)
        return tween(
            durationMillis = spatialDurationMillis ?: tweenParams.duration.normal,
            easing = tweenParams.easing,
        )
    }

    /** Spec for alpha, colour and other effects. Never overshoots. */
    public fun <T> effects(): FiniteAnimationSpec<T> =
        tween(durationMillis = effectsDurationMillis, easing = definition.effects.easing)

    public companion object {
        private val normalSpecs = MotionPreset.entries.associateWith { MotionSpec(it, false) }
        private val reducedSpecs = MotionPreset.entries.associateWith { MotionSpec(it, true) }

        /** Returns the cached [MotionSpec] for [preset] and [reducedMotion]. */
        public fun of(preset: MotionPreset, reducedMotion: Boolean = false): MotionSpec =
            (if (reducedMotion) reducedSpecs else normalSpecs).getValue(preset)
    }
}

/**
 * The motion configuration of a subtree: which preset helpers use when the caller does not name one.
 *
 * Provide it with [LocalMotion]; the default is [MotionPreset.Smooth] and needs no setup.
 */
@Immutable
public class MotionScheme(
    /** The preset used by helpers when none is given explicitly. */
    public val defaultPreset: MotionPreset = MotionPreset.Smooth,
) {
    /** Resolves the specs for [preset] (the [defaultPreset] when omitted). */
    public fun spec(preset: MotionPreset = defaultPreset, reducedMotion: Boolean = false): MotionSpec =
        MotionSpec.of(preset, reducedMotion)

    override fun equals(other: Any?): Boolean = other is MotionScheme && other.defaultPreset == defaultPreset

    override fun hashCode(): Int = defaultPreset.hashCode()
}

/** The ambient [MotionScheme]. Defaults to [MotionPreset.Smooth]; override to change the global feel. */
public val LocalMotion: ProvidableCompositionLocal<MotionScheme> = compositionLocalOf { MotionScheme() }

/**
 * Resolves the [MotionSpec] for [preset] (or the ambient default), already adapted to reduced motion
 * through [isReducedMotion].
 */
@Composable
public fun rememberMotionSpec(preset: MotionPreset? = null): MotionSpec {
    val scheme = LocalMotion.current
    val reduced = isReducedMotion()
    return remember(scheme, preset, reduced) { scheme.spec(preset ?: scheme.defaultPreset, reduced) }
}
