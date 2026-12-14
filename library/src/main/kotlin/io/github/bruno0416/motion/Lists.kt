// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * The three specs a lazy list or grid item needs for `Modifier.animateItem`. Obtain them with
 * [MotionDefaults.itemMotion] or [rememberItemMotion] and pass them to any item scope:
 *
 * ```
 * val motion = rememberItemMotion()
 * LazyColumn { items(rows, key = { it.id }) { Row(Modifier.animateItem(motion.fadeIn, motion.placement, motion.fadeOut)) } }
 * ```
 */
@Immutable
public class ItemMotion internal constructor(
    /** Fade-in of an inserted item. */
    public val fadeIn: FiniteAnimationSpec<Float>,
    /** Movement of an item whose position changed. */
    public val placement: FiniteAnimationSpec<IntOffset>,
    /** Fade-out of a removed item. */
    public val fadeOut: FiniteAnimationSpec<Float>,
)

/** Defaults for lazy list and grid item animation. */
public object MotionDefaults {
    /** Placement spec of normal motion: [MotionPreset.Smooth] spatial spring with a pixel threshold. */
    public val itemPlacementSpec: FiniteAnimationSpec<IntOffset> = itemPlacementSpec(false)

    /** Placement spec for the given reduced-motion decision. */
    public fun itemPlacementSpec(reducedMotion: Boolean): FiniteAnimationSpec<IntOffset> =
        MotionSpec.of(MotionPreset.Smooth, reducedMotion).spatial(IntOffset.VisibilityThreshold)

    /**
     * Item specs built from motion roles: an inserted item fades in with the effects spec of
     * [MotionRole.Enter], a moved item travels with the spatial spec of [placement] (a pixel
     * threshold; [MotionRole.Spatial] gives a barely visible overshoot) and a removed item fades out
     * with the effects spec of [MotionRole.Exit]. Fades never overshoot; under reduced motion the
     * placement snaps and the fades are short.
     */
    public fun itemMotion(reducedMotion: Boolean, placement: MotionRole): ItemMotion = ItemMotion(
        fadeIn = MotionRoleSpec.of(MotionRole.Enter, reducedMotion).effects(),
        placement = MotionRoleSpec.of(placement, reducedMotion).spatial(IntOffset.VisibilityThreshold),
        fadeOut = MotionRoleSpec.of(MotionRole.Exit, reducedMotion).effects(),
    )

    /** The three item specs for the given reduced-motion decision. */
    public fun itemMotion(reducedMotion: Boolean): ItemMotion {
        val spec = MotionSpec.of(MotionPreset.Smooth, reducedMotion)
        return ItemMotion(
            fadeIn = spec.effects(),
            placement = itemPlacementSpec(reducedMotion),
            fadeOut = spec.effects(),
        )
    }
}

/** The item specs for the current reduced-motion decision, remembered. */
@Composable
public fun rememberItemMotion(): ItemMotion {
    val reduced = isReducedMotion()
    return remember(reduced) { MotionDefaults.itemMotion(reduced) }
}

/**
 * Role-based item specs ([MotionDefaults.itemMotion] with [placement]) for the current reduced-motion
 * decision, remembered.
 */
@Composable
public fun rememberItemMotion(placement: MotionRole): ItemMotion {
    val reduced = isReducedMotion()
    return remember(reduced, placement) { MotionDefaults.itemMotion(reduced, placement) }
}

/** `animateItem` with the library defaults, for `LazyColumn`/`LazyRow` items. */
@Composable
public fun LazyItemScope.motionItem(): Modifier {
    val m = rememberItemMotion()
    return Modifier.animateItem(m.fadeIn, m.placement, m.fadeOut)
}

/** `animateItem` with the library defaults, for `LazyVerticalGrid`/`LazyHorizontalGrid` items. */
@Composable
public fun LazyGridItemScope.motionItem(): Modifier {
    val m = rememberItemMotion()
    return Modifier.animateItem(m.fadeIn, m.placement, m.fadeOut)
}

/** Delay maths of a content-reveal stagger. */
public object MotionStagger {
    /**
     * Start delay in milliseconds of item [index] among [count] items so that the *last* item starts
     * after [budgetMillis] and the others are spread evenly. Always 0 under [reducedMotion] and for a
     * single item. Indexes outside `0 until count` are clamped.
     */
    public fun delayMillis(
        index: Int,
        count: Int,
        budgetMillis: Int = MotionTokens.Transition.ContentStagger,
        reducedMotion: Boolean = false,
    ): Int {
        if (reducedMotion || count <= 1) return 0
        val i = index.coerceIn(0, count - 1)
        return (i.toLong() * budgetMillis / (count - 1)).toInt()
    }
}

/**
 * Fades an item in with a short upward move, starting [MotionStagger.delayMillis] after [visible]
 * became `true`. The delay is part of the animation spec, so the effect stays interruptible: flipping
 * [visible] retargets from the current alpha. Under reduced motion there is no delay and no movement.
 */
@Composable
public fun Modifier.staggerReveal(
    index: Int,
    count: Int,
    visible: Boolean = true,
    budgetMillis: Int = MotionTokens.Transition.ContentStagger,
): Modifier {
    val reduced = isReducedMotion()
    val spec = rememberMotionSpec(MotionPreset.Smooth)
    val delay = MotionStagger.delayMillis(index, count, budgetMillis, reduced)
    val alpha = animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(spec.effectsDurationMillis, delay, MotionTokens.Easing.StandardDecelerate),
        label = "staggerReveal",
    )
    return graphicsLayer {
        val a = alpha.value
        this.alpha = a
        if (!reduced) translationY = (1f - a) * RevealOffset.toPx()
    }
}

private val RevealOffset = 12.dp
