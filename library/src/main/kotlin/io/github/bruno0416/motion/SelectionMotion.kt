// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import kotlin.math.abs
import kotlin.math.floor

/**
 * Horizontal extent of a selection indicator, in the caller's units (usually pixels from the start
 * edge of the control).
 */
@Immutable
public data class SelectionSpan(
    /** Edge nearest to the start of the control. */
    public val start: Float,
    /** Edge nearest to the end of the control. */
    public val end: Float,
) {
    /** Distance between the two edges. */
    public val width: Float get() = end - start
}

/**
 * Continuous selection across a row of segments (tabs, segmented buttons, pills) whose selected
 * index can sit *between* two segments while a gesture or animation is in flight.
 *
 * The selection is a **position**: `2f` is "segment 2 selected", `1.4f` is "40 % of the way from
 * segment 1 to segment 2". A pager provides it through [selectionPosition]; a control without a
 * pager animates it with [animateSelectionPosition]. From the position the helpers derive the
 * indicator bounds ([span]) and how selected each segment looks ([weight]), so the indicator, the
 * content colour and the pages never disagree.
 *
 * Every function here is pure and safe to call in draw or layout blocks.
 */
public object SelectionMotion {

    /**
     * How much the indicator stretches toward the next segment while travelling (0 = it only
     * translates, 1 = the leading edge runs a full quadratic ahead of the trailing one). The
     * indicator is widest halfway and settles at exactly one segment.
     */
    public const val IndicatorStretch: Float = 0.6f

    /** The stretch to use: [IndicatorStretch], or 0 (plain translation) under reduced motion. */
    public fun stretch(reducedMotion: Boolean): Float = if (reducedMotion) 0f else IndicatorStretch

    /**
     * Selection position of a pager: [page] plus [offsetFraction] (-0.5..0.5 for the current page
     * of a Compose pager), clamped to the valid segments. Returns 0 when [count] is not positive.
     */
    public fun position(page: Int, offsetFraction: Float, count: Int): Float {
        if (count <= 0) return 0f
        return (page + offsetFraction).coerceIn(0f, (count - 1).toFloat())
    }

    /**
     * How selected segment [index] looks at [position]: 1 when the position is on it, falling
     * linearly to 0 one segment away.
     */
    public fun weight(position: Float, index: Int): Float = (1f - abs(position - index)).coerceIn(0f, 1f)

    /**
     * Bounds of the indicator at [position] among [count] segments whose edges are given by
     * [segmentStart] and [segmentEnd] (in increasing order). Between two segments the edges are
     * interpolated; with [stretch] above 0 the start edge eases in and the end edge eases out, so
     * whichever edge leads the travel moves first and the indicator stretches toward its target,
     * in both directions. At an integer position the span equals that segment exactly.
     */
    public fun span(
        position: Float,
        count: Int,
        stretch: Float,
        segmentStart: (Int) -> Float,
        segmentEnd: (Int) -> Float,
    ): SelectionSpan {
        require(count > 0) { "count must be positive" }
        if (count == 1) return SelectionSpan(segmentStart(0), segmentEnd(0))
        val clamped = position.coerceIn(0f, (count - 1).toFloat())
        val from = floor(clamped).toInt().coerceAtMost(count - 2)
        val fraction = clamped - from
        val s = stretch.coerceIn(0f, 1f)
        val startProgress = lerp(fraction, fraction * fraction, s)
        val endProgress = lerp(fraction, 1f - (1f - fraction) * (1f - fraction), s)
        return SelectionSpan(
            start = lerp(segmentStart(from), segmentStart(from + 1), startProgress),
            end = lerp(segmentEnd(from), segmentEnd(from + 1), endProgress),
        )
    }

    /**
     * Spring that settles a released pager and drives a programmatic page change (a tab tap): the
     * gentle spring (soft, no visible overshoot); under reduced motion it is stiffer and critically
     * damped, so the move is short and never overshoots.
     */
    public fun settleSpec(reducedMotion: Boolean): AnimationSpec<Float> =
        MotionSpec.of(MotionPreset.Gentle, reducedMotion).spatial()

    /**
     * Spring for an indicator that moves on its own (no pager): the expressive spring with its small
     * overshoot; critically damped and short under reduced motion.
     */
    public fun indicatorSpec(reducedMotion: Boolean): AnimationSpec<Float> =
        MotionSpec.of(MotionPreset.Expressive, reducedMotion).spatial()

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

/**
 * The continuous selection position of this pager (see [SelectionMotion.position]). It follows the
 * finger during a drag and the settle animation afterwards. Read it in a draw or layout block (or
 * inside a lambda passed to one) so each frame only invalidates that phase.
 */
/**
 * Animates to [page] with [animationSpec] and lands exactly on it. A spring-driven
 * `animateScrollToPage` over more than one page can stop a pixel short (rounding of the
 * accumulated scroll), leaving a 1 px sliver of the neighbour visible; the final, invisible
 * `scrollToPage` removes it. If the animation is interrupted (a new drag or tap), the
 * cancellation propagates and nothing snaps.
 */
public suspend fun PagerState.animateToPageExactly(page: Int, animationSpec: AnimationSpec<Float>) {
    animateScrollToPage(page, animationSpec = animationSpec)
    if (currentPage != page || currentPageOffsetFraction != 0f) scrollToPage(page)
}

public fun PagerState.selectionPosition(): Float =
    SelectionMotion.position(currentPage, currentPageOffsetFraction, pageCount)

/** [SelectionMotion.settleSpec] for the current reduced-motion decision ([isReducedMotion]). */
@Composable
public fun rememberSelectionSettleSpec(): AnimationSpec<Float> {
    val reduced = isReducedMotion()
    return remember(reduced) { SelectionMotion.settleSpec(reduced) }
}

/**
 * Animates a selection position toward [selectedIndex] with [SelectionMotion.indicatorSpec], for
 * segmented controls that are not driven by a pager. A new index retargets from the current value
 * and velocity. A negative index (nothing selected) leaves the position where it is.
 */
@Composable
public fun animateSelectionPosition(selectedIndex: Int): State<Float> {
    val reduced = isReducedMotion()
    val animatable = remember { Animatable(selectedIndex.coerceAtLeast(0).toFloat()) }
    LaunchedEffect(selectedIndex, reduced) {
        if (selectedIndex >= 0) animatable.animateTo(selectedIndex.toFloat(), SelectionMotion.indicatorSpec(reduced))
    }
    return animatable.asState()
}
