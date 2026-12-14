// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset

/** The axis of a shared axis transition. */
public enum class SharedAxis {
    /** Horizontal slide: peers in a forward/backward hierarchy. */
    X,

    /** Vertical slide: steps along a vertical flow. */
    Y,

    /** Scale: moving deeper into or out of a hierarchy. */
    Z,
}

/**
 * Screen-to-screen transitions as plain [ContentTransform]s. They depend on nothing but Compose
 * animation, so they plug into `AnimatedContent` and into the Navigation 3 `NavDisplay` parameters
 * (`transitionSpec`, `popTransitionSpec`, `predictivePopTransitionSpec`) alike:
 *
 * ```
 * NavDisplay(
 *     backStack = backStack,
 *     transitionSpec = { MotionNavigation.sharedAxis(SharedAxis.X, forward = true, reducedMotion) },
 *     popTransitionSpec = { MotionNavigation.sharedAxis(SharedAxis.X, forward = false, reducedMotion) },
 *     predictivePopTransitionSpec = { MotionNavigation.predictivePop(reducedMotion) },
 *     /* ... */
 * )
 * ```
 *
 * The builders are not composable: read `isReducedMotion()` once in the caller and pass it in.
 * Under reduced motion every transition becomes a plain crossfade of
 * [MotionTokens.ReducedDuration.Medium].
 */
public object MotionNavigation {
    /** Fraction of the content extent a shared axis slide travels (about 30 dp on a phone). */
    public const val AxisDistanceFraction: Float = 0.08f

    /** Initial scale of the incoming content of a fade through. */
    public const val FadeThroughScale: Float = 0.92f

    /** Scale the entering (or leaving) content starts from (or ends at) on the Z axis. */
    public const val ZAxisScale: Float = 0.8f

    /** Duration of the outgoing fade: 30 % of the medium duration (90 ms). */
    public const val OutgoingFadeMillis: Int = MotionTokens.Duration.Medium * 3 / 10

    /** Duration of the incoming fade: the remaining 70 % of the medium duration (210 ms). */
    public const val IncomingFadeMillis: Int = MotionTokens.Duration.Medium - OutgoingFadeMillis

    private val crossfade: ContentTransform
        get() = fadeIn(tween(MotionTokens.ReducedDuration.Medium)) togetherWith
            fadeOut(tween(MotionTokens.ReducedDuration.Medium))

    private fun incomingFade(): EnterTransition =
        fadeIn(tween(IncomingFadeMillis, OutgoingFadeMillis, MotionTokens.Easing.StandardDecelerate))

    private fun outgoingFade(): ExitTransition =
        fadeOut(tween(OutgoingFadeMillis, 0, MotionTokens.Easing.StandardAccelerate))

    private fun <T> slideSpec() = tween<T>(MotionTokens.Duration.Medium, 0, MotionTokens.Easing.Emphasized)

    /**
     * Fade through: the outgoing content fades out, then the incoming content fades in while scaling
     * up slightly. For destinations that are not related to each other (bottom navigation).
     */
    public fun fadeThrough(reducedMotion: Boolean = false): ContentTransform {
        if (reducedMotion) return crossfade
        val scale = scaleIn(tween(MotionTokens.Duration.Medium, 0, MotionTokens.Easing.Emphasized), FadeThroughScale)
        return (incomingFade() + scale) togetherWith outgoingFade()
    }

    /**
     * Shared axis along [axis]. [forward] is `true` when navigating deeper (push) and `false` when
     * going back (pop); the content always moves in the direction of travel.
     */
    public fun sharedAxis(axis: SharedAxis, forward: Boolean, reducedMotion: Boolean = false): ContentTransform {
        if (reducedMotion) return crossfade
        val sign = if (forward) 1 else -1
        return when (axis) {
            SharedAxis.X -> (
                incomingFade() + slideInHorizontally(slideSpec<IntOffset>()) { (it * AxisDistanceFraction).toInt() * sign }
                ) togetherWith (
                outgoingFade() + slideOutHorizontally(slideSpec<IntOffset>()) { -(it * AxisDistanceFraction).toInt() * sign }
                )
            SharedAxis.Y -> (
                incomingFade() + slideInVertically(slideSpec<IntOffset>()) { (it * AxisDistanceFraction).toInt() * sign }
                ) togetherWith (
                outgoingFade() + slideOutVertically(slideSpec<IntOffset>()) { -(it * AxisDistanceFraction).toInt() * sign }
                )
            SharedAxis.Z -> {
                val zSpec = tween<Float>(MotionTokens.Duration.Medium, 0, MotionTokens.Easing.Emphasized)
                val enterScale = if (forward) ZAxisScale else 1f / ZAxisScale
                val exitScale = if (forward) 1f / ZAxisScale else ZAxisScale
                ContentTransform(
                    targetContentEnter = incomingFade() + scaleIn(zSpec, enterScale),
                    initialContentExit = outgoingFade() + scaleOut(zSpec, exitScale),
                    targetContentZIndex = if (forward) 0f else -1f,
                )
            }
        }
    }

    /** Shortcut for `sharedAxis(SharedAxis.X, ...)`. */
    public fun sharedAxisX(forward: Boolean, reducedMotion: Boolean = false): ContentTransform =
        sharedAxis(SharedAxis.X, forward, reducedMotion)

    /** Shortcut for `sharedAxis(SharedAxis.Y, ...)`. */
    public fun sharedAxisY(forward: Boolean, reducedMotion: Boolean = false): ContentTransform =
        sharedAxis(SharedAxis.Y, forward, reducedMotion)

    /** Shortcut for `sharedAxis(SharedAxis.Z, ...)`. */
    public fun sharedAxisZ(forward: Boolean, reducedMotion: Boolean = false): ContentTransform =
        sharedAxis(SharedAxis.Z, forward, reducedMotion)

    /**
     * Transition for a predictive back that was committed: the leaving screen shrinks to
     * [MotionTokens.Scale.PredictiveBack] and fades while the previous screen is revealed underneath.
     * Linear easing so it continues smoothly from the gesture position.
     */
    public fun predictivePop(reducedMotion: Boolean = false): ContentTransform {
        if (reducedMotion) return crossfade
        val spec = tween<Float>(MotionTokens.Duration.Medium, 0, MotionTokens.Easing.Standard)
        return ContentTransform(
            targetContentEnter = fadeIn(spec),
            initialContentExit = fadeOut(spec) + scaleOut(spec, MotionTokens.Scale.PredictiveBack),
            targetContentZIndex = -1f,
        )
    }
}
