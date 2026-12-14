// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.util.fastAny
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Press feedback: the element scales down to [pressedScale] the instant a finger touches it and
 * springs back on release or when a parent takes over the gesture (for example a scroll).
 *
 * The touch is only observed (in the initial pass); it is never consumed, so clicks and scrolling keep
 * working. The animation is an interruptible spring and is skipped under reduced motion (the callback
 * still fires).
 *
 * @param preset the spring to use instead of the default, the spatial spec of [MotionRole.Press]
 *   (critically damped, about 105 ms).
 * @param onPressedChange called when the pressed state changes, for state mirroring and tests.
 */
@Composable
public fun Modifier.pressFeedback(
    enabled: Boolean = true,
    pressedScale: Float = MotionTokens.Scale.Pressed,
    preset: MotionPreset? = null,
    onPressedChange: ((Boolean) -> Unit)? = null,
): Modifier {
    val reduced = isReducedMotion()
    val spec = rememberPressSpec(preset)
    val scale = remember { Animatable(1f) }
    val currentSpec by rememberUpdatedState(spec)
    val callback by rememberUpdatedState(onPressedChange)
    return this
        .pointerInput(enabled, reduced, pressedScale) {
            if (!enabled) return@pointerInput
            coroutineScope {
              val scope = this
              awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                callback?.invoke(true)
                if (!reduced) scope.launch { scale.animateTo(pressedScale, currentSpec) }
                do {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val stolen = event.changes.fastAny { it.isConsumed && it.positionChanged() }
                    val pressed = event.changes.fastAny { it.pressed && !it.changedToUp() }
                } while (pressed && !stolen)
                callback?.invoke(false)
                scope.launch { scale.animateTo(1f, currentSpec) }
              }
            }
        }
        .graphicsLayer {
            val s = scale.value
            scaleX = s
            scaleY = s
        }
}

/**
 * Press feedback driven by a clickable's [interactionSource] instead of raw pointer input: the scale
 * follows `PressInteraction`s, which `clickable` delays inside scrollable containers and never emits
 * when a child (an icon button on the element) handles the touch. Use it on items of scrolling
 * grids, so starting a scroll does not flash the item under the finger. Skipped under reduced
 * motion.
 *
 * @param preset the spring to use instead of the default, the spatial spec of [MotionRole.Press].
 */
@Composable
public fun Modifier.pressFeedback(
    interactionSource: InteractionSource,
    pressedScale: Float = MotionTokens.Scale.Pressed,
    preset: MotionPreset? = null,
): Modifier {
    val reduced = isReducedMotion()
    val spec = rememberPressSpec(preset)
    val currentSpec by rememberUpdatedState(spec)
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed, reduced) {
        scale.animateTo(if (pressed && !reduced) pressedScale else 1f, currentSpec)
    }
    return this.graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/** Spatial spec of a press: [preset] when given, otherwise [MotionRole.Press]; remembered. */
@Composable
private fun rememberPressSpec(preset: MotionPreset?): FiniteAnimationSpec<Float> {
    val reduced = isReducedMotion()
    val scheme = LocalMotion.current
    return remember(preset, reduced, scheme) {
        if (preset == null) {
            MotionRoleSpec.of(MotionRole.Press, reduced).spatial()
        } else {
            scheme.spec(preset, reduced).spatial()
        }
    }
}

/**
 * A short "pop" every time [key] changes (not on first composition): the element scales up to
 * [peakScale] and settles back with the expressive spring. Meant for a favourite or selection
 * toggle. A new change interrupts a running pop from its current scale. Does nothing under reduced
 * motion.
 */
@Composable
public fun Modifier.popOnChange(key: Any?, peakScale: Float = MotionTokens.Scale.Pop): Modifier {
    val reduced = isReducedMotion()
    val up = rememberMotionSpec(MotionPreset.Snappy)
    val down = rememberMotionSpec(MotionPreset.Expressive)
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(key) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (reduced) return@LaunchedEffect
        scale.animateTo(peakScale, up.spatial())
        scale.animateTo(1f, down.spatial())
    }
    return graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}
