// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch

/**
 * Applies the predictive back preview to a surface: it scales from 1 to [minScale] and its corners
 * grow from 0 to [maxCornerRadius] as [progress] goes from 0 to 1.
 *
 * [progress] is read in the layer block, so a changing value redraws the layer without recomposing.
 * The preview follows the finger directly, so it is kept under reduced motion.
 */
public fun Modifier.predictiveBackScale(
    progress: () -> Float,
    minScale: Float = MotionTokens.Scale.PredictiveBack,
    maxCornerRadius: Dp = MotionTokens.PredictiveBackCornerDp.dp,
): Modifier = graphicsLayer {
    val p = progress().coerceIn(0f, 1f)
    if (p > 0f) {
        val s = PredictiveBackMath.scale(p, minScale)
        scaleX = s
        scaleY = s
        shape = RoundedCornerShape(PredictiveBackMath.cornerRadius(p, maxCornerRadius.toPx()))
        clip = true
    }
}

/** Pure mapping of the predictive back preview (unit-tested). Progress is clamped to 0..1. */
internal object PredictiveBackMath {
    /** Scale at [progress]: 1 at rest, [minScale] when the gesture is fully progressed. */
    fun scale(progress: Float, minScale: Float): Float = lerp(1f, minScale, progress.coerceIn(0f, 1f))

    /** Corner radius (px) at [progress]: 0 at rest, [maxCornerPx] when fully progressed. */
    fun cornerRadius(progress: Float, maxCornerPx: Float): Float = lerp(0f, maxCornerPx, progress.coerceIn(0f, 1f))
}

/**
 * Wraps [content] in a predictive back handler that previews the back gesture with
 * [predictiveBackScale] and calls [onBack] when the gesture is committed. When the gesture is
 * cancelled the preview springs back to rest (interruptible, no overshoot).
 *
 * Use it on the screen that would be popped. Mind that `onBack` should pop the screen immediately: the
 * preview state is dropped together with the composable.
 */
@Composable
public fun PredictiveBackScale(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val spec = rememberMotionSpec(MotionPreset.Snappy)
    val scope = rememberCoroutineScope()
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { progress.snapTo(it.progress) }
            onBack()
        } catch (cancelled: CancellationException) {
            scope.launch { progress.animateTo(0f, spec.spatial()) }
            throw cancelled
        }
    }
    Box(modifier.predictiveBackScale({ progress.value })) { content() }
}
