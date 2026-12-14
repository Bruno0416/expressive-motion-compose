// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Switches between two contents (for example a regular and a filled icon) with a crossfade and a
 * small scale, driven by [selected]. Reversible mid-flight. Under reduced motion it is a plain fade.
 * It has no dependency on any icon set: the contents are arbitrary composables.
 */
@Composable
public fun AnimatedSelection(
    selected: Boolean,
    selectedContent: @Composable () -> Unit,
    unselectedContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    preset: MotionPreset = MotionPreset.Smooth,
    contentAlignment: Alignment = Alignment.Center,
) {
    val spec = rememberMotionSpec(preset)
    AnimatedContent(
        targetState = selected,
        modifier = modifier,
        transitionSpec = {
            val fade = spec.effects<Float>()
            if (spec.reducedMotion) {
                fadeIn(fade) togetherWith fadeOut(fade)
            } else {
                val scaleSpec = spec.spatial<Float>()
                (fadeIn(fade) + scaleIn(scaleSpec, SelectionScale)) togetherWith
                    (fadeOut(fade) + scaleOut(scaleSpec, SelectionScale)) using SizeTransform(clip = false)
            }
        },
        contentAlignment = contentAlignment,
        label = "AnimatedSelection",
    ) { isSelected ->
        if (isSelected) selectedContent() else unselectedContent()
    }
}

private const val SelectionScale: Float = 0.8f

/**
 * Shows [content] with an expand-and-fade (collapse-and-fade when [visible] becomes `false`),
 * sizing the container smoothly. Interruptible: toggling mid-flight reverses from the current size.
 */
@Composable
public fun ExpandCollapse(
    visible: Boolean,
    modifier: Modifier = Modifier,
    preset: MotionPreset = MotionPreset.Smooth,
    content: @Composable () -> Unit,
) {
    val spec = rememberMotionSpec(preset)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(spec.spatial(IntSize.VisibilityThreshold)) + fadeIn(spec.effects()),
        exit = shrinkVertically(spec.spatial(IntSize.VisibilityThreshold)) + fadeOut(spec.effects()),
    ) { content() }
}

/**
 * Crossfades a placeholder ([skeleton]) into the real [content] when [isLoading] becomes `false`.
 * Reversible, and a plain, short fade under reduced motion.
 */
@Composable
public fun SkeletonCrossfade(
    isLoading: Boolean,
    skeleton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    preset: MotionPreset = MotionPreset.Smooth,
    content: @Composable () -> Unit,
) {
    val spec = rememberMotionSpec(preset)
    Crossfade(targetState = isLoading, modifier = modifier, animationSpec = spec.effects(), label = "SkeletonCrossfade") { loading ->
        Box { if (loading) skeleton() else content() }
    }
}

/**
 * Animates a progress value (0..1) towards [target] so that coarse determinate updates look smooth.
 * Under reduced motion it follows [target] with the short reduced fade.
 */
@Composable
public fun animateProgress(target: Float, preset: MotionPreset = MotionPreset.Gentle): State<Float> {
    val spec = rememberMotionSpec(preset)
    return animateFloatAsState(target.coerceIn(0f, 1f), spec.effects(), label = "animateProgress")
}

/**
 * Animates the corner radius of a rounded shape towards [targetRadius] with the spatial spec of
 * [preset]. Use it for chips, cards and containers that change shape with their state.
 */
@Composable
public fun animateShape(targetRadius: Dp, preset: MotionPreset = MotionPreset.Smooth): RoundedCornerShape {
    val spec = rememberMotionSpec(preset)
    val radius by animateDpAsState(targetRadius.coerceAtLeast(0.dp), spec.spatial(), label = "animateShape")
    return RoundedCornerShape(radius)
}

/**
 * Animates the corner radius of a rounded shape towards [targetRadius] with the spatial spec of
 * [role] (usually [MotionRole.Selection] for a control changing state). The radius may overshoot
 * slightly with the role's spring but never drops below zero.
 */
@Composable
public fun animateShape(targetRadius: Dp, role: MotionRole): RoundedCornerShape {
    val spec = rememberMotionRole(role)
    val radius by animateDpAsState(targetRadius.coerceAtLeast(0.dp), spec.spatial(), label = "animateShape")
    return RoundedCornerShape(radius.coerceAtLeast(0.dp))
}

/**
 * [ExpandCollapse] driven by a [MotionRole]: the size follows the role's spatial spec (for example
 * [MotionRole.Spatial]) and the fade its effects spec, so the content opacity never overshoots.
 * Interruptible; under reduced motion the size snaps and the content fades briefly.
 */
@Composable
public fun ExpandCollapse(
    visible: Boolean,
    role: MotionRole,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spec = rememberMotionRole(role)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = expandVertically(spec.spatial(IntSize.VisibilityThreshold)) + fadeIn(spec.effects()),
        exit = shrinkVertically(spec.spatial(IntSize.VisibilityThreshold)) + fadeOut(spec.effects()),
    ) { content() }
}

/**
 * Animates a [Float] value (alpha, rotation, scale...) with the effects spec of [preset].
 */
@Composable
public fun animateEffect(target: Float, preset: MotionPreset = MotionPreset.Smooth): State<Float> {
    val spec = rememberMotionSpec(preset)
    return animateFloatAsState(target, spec.effects(), label = "animateEffect")
}
