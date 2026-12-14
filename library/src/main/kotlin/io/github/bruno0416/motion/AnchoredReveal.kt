// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Animated values of a surface that opens from an anchor: a menu, a dropdown, a popover.
 *
 * Three interruptible values drive it (all `Animatable`, so reopening mid-close continues from the
 * current values instead of restarting):
 * - [progress], the eased panel progress (opacity and scale): [MotionTokens.Duration.MenuOpen] with
 *   [MotionTokens.Easing.MenuEnter], [MotionTokens.Duration.MenuClose] with
 *   [MotionTokens.Easing.MenuExit];
 * - [reveal], the clip reveal from the anchor side: [MotionTokens.Duration.MenuRevealOpen] /
 *   [MotionTokens.Duration.MenuRevealClose] with [MotionTokens.Easing.MenuStandard];
 * - [contentAlpha], the content fade, during the first [MotionTokens.Transition.MenuContentFadeFraction]
 *   of the open and of the close.
 *
 * Under reduced motion there is no scale and no clip reveal: [reveal] snaps and the panel and its
 * content fade for [MotionTokens.ReducedDuration.MenuFade].
 *
 * Create it with [rememberAnchoredReveal]; apply it with [anchoredReveal].
 */
@Stable
public class AnchoredRevealState internal constructor() {
    private val panel = Animatable(0f)
    private val clip = Animatable(0f)
    private val content = Animatable(0f)

    /** The last requested state; plain field, the caller recomposes when it changes. */
    internal var expanded: Boolean = false

    /** Whether reduced motion is on: no scale and no clip reveal, only a short fade. */
    public var reducedMotion: Boolean by mutableStateOf(false)
        internal set

    /** Eased panel progress, 0 (closed) to 1 (open). Drives opacity and scale; never outside 0..1. */
    public val progress: Float get() = panel.value.coerceIn(0f, 1f)

    /** Fraction of the panel revealed from its anchor side, 0..1. */
    public val reveal: Float get() = clip.value.coerceIn(0f, 1f)

    /** Opacity of the panel content, 0..1. */
    public val contentAlpha: Float get() = content.value.coerceIn(0f, 1f)

    /**
     * Whether the surface must stay composed: it is open or opening, or it is still closing. Compose
     * the popup (or overlay) only while this is `true`.
     */
    public val isVisible: Boolean get() = AnchoredRevealMath.isVisible(expanded, panel.value)

    internal suspend fun animateTo(expanded: Boolean, reduced: Boolean): Unit = coroutineScope {
        // Nothing to animate (a closed surface composed for the first time): starting a 0 -> 0
        // animation would only mark the state as running.
        if (AnchoredRevealMath.isAtRest(expanded, panel.value, clip.value, content.value)) return@coroutineScope
        val target = if (expanded) 1f else 0f
        launch { panel.animateTo(target, AnchoredRevealMath.panelSpec(expanded, reduced, panel.value)) }
        launch { content.animateTo(target, AnchoredRevealMath.contentSpec(expanded, reduced, content.value)) }
        launch {
            if (reduced) clip.snapTo(target) else clip.animateTo(target, AnchoredRevealMath.revealSpec(expanded, clip.value))
        }
    }
}

/**
 * Remembers an [AnchoredRevealState] that follows [expanded]. Toggling mid-flight retargets from the
 * current values. Honours [isReducedMotion].
 */
@Composable
public fun rememberAnchoredReveal(expanded: Boolean): AnchoredRevealState {
    val reduced = isReducedMotion()
    val state = remember { AnchoredRevealState() }
    state.expanded = expanded
    state.reducedMotion = reduced
    LaunchedEffect(state, expanded, reduced) { state.animateTo(expanded, reduced) }
    return state
}

/**
 * Applies an [AnchoredRevealState] to a surface: opacity follows [AnchoredRevealState.progress]; the
 * surface scales from [MotionTokens.Scale.MenuCollapsed] to 1 around its anchor edge and is clipped
 * by a window that grows from that edge ([AnchoredRevealState.reveal]). The clip moves, the content
 * does not: it is revealed, not squashed.
 *
 * Put it before the surface's own background and shape so the window clips them.
 *
 * @param fromTop `true` when the surface opens below its anchor (its top edge is the anchor edge),
 *   `false` when it opens above it.
 * @param clipShape shape of the moving reveal window, normally the surface's own shape, so the
 *   leading edge of the reveal is rounded like the surface.
 * @param pivotFractionX horizontal transform origin: 0 for the start edge in left-to-right layouts,
 *   1 for right-to-left.
 */
public fun Modifier.anchoredReveal(
    state: AnchoredRevealState,
    fromTop: Boolean,
    clipShape: Shape,
    pivotFractionX: Float = 0f,
): Modifier = this
    .graphicsLayer {
        alpha = state.progress
        if (!state.reducedMotion) {
            val reveal = state.reveal
            val scale = AnchoredRevealMath.scale(state.progress)
            scaleX = scale
            scaleY = scale
            translationY = AnchoredRevealMath.clipShift(reveal, size.height, fromTop)
            transformOrigin = TransformOrigin(pivotFractionX, AnchoredRevealMath.pivotFractionY(reveal, fromTop))
            shape = clipShape
            clip = true
        }
    }
    .graphicsLayer {
        // Cancels the window's shift for the content, so only the clip window moves.
        if (!state.reducedMotion) translationY = -AnchoredRevealMath.clipShift(state.reveal, size.height, fromTop)
    }

/**
 * Animates the rotation, in degrees, of a disclosure indicator (the chevron of a dropdown): 0 when
 * closed, [openDegrees] when open. It turns with a quick, barely underdamped spring when opening
 * ([MotionTokens.Spring.DisclosureOpenStiffness]) and a softer, critically damped one when closing
 * ([MotionTokens.Spring.DisclosureCloseStiffness]); it snaps under reduced motion.
 */
@Composable
public fun animateDisclosureRotation(expanded: Boolean, openDegrees: Float = DisclosureOpenDegrees): State<Float> {
    val reduced = isReducedMotion()
    return animateFloatAsState(
        targetValue = if (expanded) openDegrees else 0f,
        animationSpec = AnchoredRevealMath.disclosureSpec(expanded, reduced),
        label = "animateDisclosureRotation",
    )
}

private const val DisclosureOpenDegrees: Float = 180f

/** Pure maths of [anchoredReveal] and [animateDisclosureRotation], unit-tested on the JVM. */
internal object AnchoredRevealMath {

    /**
     * Whether the surface must stay composed: requested open, or not yet fully closed. The panel
     * eases with tweens that never leave 0..1, so `panel > 0` covers the whole closing animation; a
     * closed panel at rest is never visible, even while a no-op animation runs (a focusable popup
     * composed for a frame steals window focus and aborts a system back gesture in progress).
     */
    fun isVisible(expanded: Boolean, panel: Float): Boolean = expanded || panel > 0f

    /** Whether the three animated values already sit at the target of [expanded]. */
    fun isAtRest(expanded: Boolean, panel: Float, clip: Float, content: Float): Boolean {
        val target = if (expanded) 1f else 0f
        return panel == target && clip == target && content == target
    }

    /** Panel scale for an eased [progress]: [MotionTokens.Scale.MenuCollapsed] to 1. */
    fun scale(progress: Float): Float {
        val collapsed = MotionTokens.Scale.MenuCollapsed
        return collapsed + (1f - collapsed) * progress.coerceIn(0f, 1f)
    }

    /**
     * Vertical shift of the reveal window for a [reveal] fraction of a surface [height]: the window
     * (as tall as the surface) is pushed toward the anchor by the hidden part, so only the revealed
     * part next to the anchor is visible. Negative (upward) when the surface opens downward.
     */
    fun clipShift(reveal: Float, height: Float, fromTop: Boolean): Float {
        val hidden = (1f - reveal.coerceIn(0f, 1f)) * height
        return if (fromTop) -hidden else hidden
    }

    /**
     * Vertical transform origin of the shifted window layer, as a fraction of its height, chosen so
     * the surface's anchor edge stays fixed while it scales.
     */
    fun pivotFractionY(reveal: Float, fromTop: Boolean): Float {
        val shown = reveal.coerceIn(0f, 1f)
        return if (fromTop) 1f - shown else shown
    }

    /**
     * Duration of the part of a [fullMillis] animation still to run from [current] to [target] on a
     * 0..1 scale, so an interrupted animation keeps its pace instead of restarting at full length.
     */
    fun remainingDuration(fullMillis: Int, current: Float, target: Float): Int =
        (fullMillis * abs(target - current.coerceIn(0f, 1f))).roundToInt()

    /** Duration of the content fade for a panel animation of [panelMillis]. */
    fun contentFadeDuration(panelMillis: Int): Int =
        (panelMillis * MotionTokens.Transition.MenuContentFadeFraction).roundToInt()

    fun panelSpec(expanding: Boolean, reduced: Boolean, current: Float): TweenSpec<Float> {
        val target = if (expanding) 1f else 0f
        if (reduced) return tween(remainingDuration(MotionTokens.ReducedDuration.MenuFade, current, target), easing = LinearEasing)
        val full = if (expanding) MotionTokens.Duration.MenuOpen else MotionTokens.Duration.MenuClose
        val easing = if (expanding) MotionTokens.Easing.MenuEnter else MotionTokens.Easing.MenuExit
        return tween(remainingDuration(full, current, target), easing = easing)
    }

    fun contentSpec(expanding: Boolean, reduced: Boolean, current: Float): TweenSpec<Float> {
        val target = if (expanding) 1f else 0f
        if (reduced) return tween(remainingDuration(MotionTokens.ReducedDuration.MenuFade, current, target), easing = LinearEasing)
        val panel = if (expanding) MotionTokens.Duration.MenuOpen else MotionTokens.Duration.MenuClose
        return tween(remainingDuration(contentFadeDuration(panel), current, target), easing = MotionTokens.Easing.MenuStandard)
    }

    fun revealSpec(expanding: Boolean, current: Float): TweenSpec<Float> {
        val target = if (expanding) 1f else 0f
        val full = if (expanding) MotionTokens.Duration.MenuRevealOpen else MotionTokens.Duration.MenuRevealClose
        return tween(remainingDuration(full, current, target), easing = MotionTokens.Easing.MenuStandard)
    }

    fun disclosureSpec(opening: Boolean, reduced: Boolean): FiniteAnimationSpec<Float> = when {
        reduced -> snap()
        opening -> spring(MotionTokens.Spring.DisclosureOpenDamping, MotionTokens.Spring.DisclosureOpenStiffness)
        else -> spring(MotionTokens.Spring.DisclosureCloseDamping, MotionTokens.Spring.DisclosureCloseStiffness)
    }
}
