// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

/**
 * The shared phase (0..1) of every shimmer under one [ShimmerHost], so all skeletons sweep in sync
 * from one animation.
 */
@Immutable
public class ShimmerClock internal constructor(
    /** Whether the clock is ticking. A stopped clock makes [shimmer] draw nothing. */
    public val running: Boolean,
    internal val phase: State<Float>,
)

/** The clock of the nearest [ShimmerHost], or `null` when there is none. */
public val LocalShimmerClock: ProvidableCompositionLocal<ShimmerClock?> = compositionLocalOf { null }

private val StoppedPhase: State<Float> = object : State<Float> {
    override val value: Float get() = 0f
}

/**
 * Runs one infinite transition for all [shimmer] modifiers inside [content], instead of one per
 * skeleton. Pass `active = isLoading` so no animation clock runs once content is shown. The clock
 * also stops under reduced motion.
 */
@Composable
public fun ShimmerHost(active: Boolean = true, content: @Composable () -> Unit) {
    val clock = rememberShimmerClock(active)
    CompositionLocalProvider(LocalShimmerClock provides clock) { content() }
}

@Composable
private fun rememberShimmerClock(active: Boolean): ShimmerClock {
    val running = active && !isReducedMotion()
    if (!running) return remember { ShimmerClock(false, StoppedPhase) }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(MotionTokens.Transition.ShimmerCycle, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerPhase",
    )
    return remember(phase) { ShimmerClock(true, phase) }
}

/**
 * Sweeps a soft [highlight] band across the element, on top of whatever the element already draws
 * (its skeleton background). Draw it on a placeholder, never on real content.
 *
 * Cost model: the gradient shader and paint are created once per size inside `drawWithCache`; each
 * frame only sets a translation matrix and fills one rectangle, with no allocation, and only the draw
 * phase is invalidated. Nothing is drawn, and no animation runs, when [visible] is `false` or under
 * reduced motion. Without a [ShimmerHost] the modifier runs its own clock.
 *
 * Clip the element (rounded corners) before applying the modifier. Pass a moderate contrast
 * [highlight], for example the surface colour at 40 % alpha.
 *
 * @param highlight colour of the sweeping band; its alpha is the peak opacity.
 * @param bandFraction width of the band relative to the element width.
 */
@Composable
public fun Modifier.shimmer(
    highlight: Color,
    visible: Boolean = true,
    bandFraction: Float = 0.5f,
): Modifier {
    if (!visible || isReducedMotion()) return this
    val hostClock = LocalShimmerClock.current
    val phase = if (hostClock != null) {
        if (!hostClock.running) return this
        hostClock.phase
    } else {
        ownPhase()
    }
    val argb = highlight.toArgb()
    val transparent = highlight.copy(alpha = 0f).toArgb()
    return drawWithCache {
        val band = ShimmerMath.bandWidth(size.width, bandFraction)
        val shader = LinearGradient(
            0f, 0f, band, 0f,
            intArrayOf(transparent, argb, transparent),
            null,
            Shader.TileMode.CLAMP,
        )
        val paint = Paint().apply {
            isAntiAlias = false
            this.shader = shader
        }
        val matrix = Matrix()
        val width = size.width
        val height = size.height
        onDrawWithContent {
            drawContent()
            matrix.setTranslate(ShimmerMath.bandOffset(phase.value, width, band), 0f)
            shader.setLocalMatrix(matrix)
            drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, width, height, paint) }
        }
    }
}

/** Pure geometry of the shimmer sweep (unit-tested). */
internal object ShimmerMath {
    /** Width of the highlight band for an element [width] wide. */
    fun bandWidth(width: Float, bandFraction: Float): Float = width * bandFraction

    /**
     * Horizontal translation of the band at [phase] (0..1): the band starts fully before the start
     * edge (`-band`) and ends fully past the end edge (`width`), so each cycle enters and leaves
     * cleanly.
     */
    fun bandOffset(phase: Float, width: Float, band: Float): Float = -band + (width + band) * phase
}

@Composable
private fun ownPhase(): State<Float> {
    val transition = rememberInfiniteTransition(label = "shimmerOwn")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(MotionTokens.Transition.ShimmerCycle, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerOwnPhase",
    )
}
