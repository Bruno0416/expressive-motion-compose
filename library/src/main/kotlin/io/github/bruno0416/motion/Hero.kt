// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

/** The enclosing [SharedTransitionScope] provided by [MotionSharedLayout], or `null` outside one. */
public val LocalSharedTransitionScope: ProvidableCompositionLocal<SharedTransitionScope?> =
    compositionLocalOf { null }

/**
 * The [AnimatedVisibilityScope] of the screen the composable belongs to, provided by
 * [ProvideHeroVisibility], or `null` when none was provided.
 */
public val LocalHeroVisibilityScope: ProvidableCompositionLocal<AnimatedVisibilityScope?> =
    compositionLocalOf { null }

/**
 * Root of every hero (shared element) transition: wraps `SharedTransitionLayout` and publishes its
 * scope to [heroElement] and [heroBounds]. Place it once above the `AnimatedContent`, `NavDisplay` or
 * `AnimatedVisibility` that swaps the screens.
 *
 * ```
 * MotionSharedLayout {
 *     AnimatedContent(screen) { target ->
 *         ProvideHeroVisibility(this) { /* ... Modifier.heroElement("key") ... */ }
 *     }
 * }
 * ```
 */
@Composable
public fun MotionSharedLayout(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val imageRegistry = remember { SharedImageRegistry() }
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this,
            LocalSharedImageRegistry provides imageRegistry,
        ) { content() }
    }
}

/**
 * Publishes [scope] (the receiver of `AnimatedContent`, `AnimatedVisibility` or the Navigation 3
 * entry content) to the hero modifiers inside [content].
 */
@Composable
public fun ProvideHeroVisibility(scope: AnimatedVisibilityScope, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalHeroVisibilityScope provides scope) { content() }
}

/**
 * The resolved, pure numbers of a [HeroSpec] for one reduced-motion decision.
 *
 * Under reduced motion a hero becomes a crossfade: bounds snap to the target and both contents fade
 * for [MotionTokens.Transition.ReducedHero].
 */
@Immutable
public class HeroParameters internal constructor(
    /** Whether this is the crossfade (reduced motion) variant. */
    public val crossfade: Boolean,
    /** Delay before the incoming content fades in (end of phase one), in milliseconds. */
    public val enterDelayMillis: Int,
    /** Duration of the incoming content fade, in milliseconds. */
    public val enterDurationMillis: Int,
    /** Duration of the outgoing content fade, in milliseconds. */
    public val exitDurationMillis: Int,
    /** Duration of the corner radius morph, in milliseconds. */
    public val cornerMillis: Int,
    /** Stiffness of the bounds spring (ignored when [crossfade]). */
    public val stiffness: Float,
    /** Damping ratio of the bounds spring (ignored when [crossfade]). */
    public val damping: Float,
) {
    /** Bounds animation: a spring, or an instant jump for the crossfade variant. */
    public val boundsTransform: BoundsTransform =
        if (crossfade) {
            BoundsTransform { _, _ -> snap() }
        } else {
            BoundsTransform { _, _ ->
                spring(dampingRatio = damping, stiffness = stiffness, visibilityThreshold = Rect.VisibilityThreshold)
            }
        }

    /** Fade-in of the incoming content. */
    public val enter: EnterTransition =
        fadeIn(tween(enterDurationMillis, enterDelayMillis, MotionTokens.Easing.StandardDecelerate))

    /** Fade-out of the outgoing content. */
    public val exit: ExitTransition = fadeOut(tween(exitDurationMillis, 0, MotionTokens.Easing.StandardAccelerate))
}

/**
 * Description of a hero transition. Use the presets in [MotionTransitions] or build your own.
 *
 * The chained phases follow the design audit: the outgoing content fades during
 * [MotionTokens.Transition.HeroPhaseOne] (150 ms) while the bounds spring starts, then the incoming
 * content fades in until [openMillis] is reached.
 */
@Immutable
public class HeroSpec(
    /** Nominal duration of the opening direction, in milliseconds. */
    public val openMillis: Int,
    /** Nominal duration of the closing direction, in milliseconds. */
    public val closeMillis: Int,
    /** Stiffness of the bounds spring. */
    public val stiffness: Float,
    /** Damping ratio of the bounds spring. */
    public val damping: Float,
    /** How `heroBounds` resizes content while the bounds change. */
    public val resizeMode: ResizeMode,
    /** Z index of the shared content inside the overlay. */
    public val zIndexInOverlay: Float = 0f,
) {
    /** Resolves the numbers for [reducedMotion]. */
    public fun resolve(reducedMotion: Boolean): HeroParameters =
        if (reducedMotion) {
            HeroParameters(
                crossfade = true,
                enterDelayMillis = 0,
                enterDurationMillis = MotionTokens.Transition.ReducedHero,
                exitDurationMillis = MotionTokens.Transition.ReducedHero,
                cornerMillis = MotionTokens.Transition.ReducedHero,
                stiffness = stiffness,
                damping = MotionTokens.Spring.ReducedDamping,
            )
        } else {
            val phaseOne = MotionTokens.Transition.HeroPhaseOne
            HeroParameters(
                crossfade = false,
                enterDelayMillis = phaseOne,
                enterDurationMillis = (openMillis - phaseOne).coerceAtLeast(0),
                exitDurationMillis = closeMillis / 2,
                cornerMillis = openMillis,
                stiffness = stiffness,
                damping = damping,
            )
        }
}

/** Ready-made [HeroSpec]s for common transitions. */
public object MotionTransitions {
    /** Search bar to search screen (350 ms open, 300 ms close). Container, remeasures content. */
    public fun searchHero(): HeroSpec = SearchHero

    /**
     * Image thumbnail to a fullscreen view (400 ms), crop resize. Use with [heroElement]. The name is
     * historical and kept for binary compatibility; it fits any image or media hero.
     */
    public fun wallpaperHero(): HeroSpec = ImageHero

    /** Card or cover to a detail header (400 ms), crop resize. Use with [heroBounds]. */
    public fun collectionHero(): HeroSpec = CollectionHero

    /** Generic container transform, e.g. a compact control to an expanded surface (300 ms). */
    public fun containerHero(): HeroSpec = ContainerHero

    private val SearchHero = HeroSpec(
        openMillis = MotionTokens.Transition.SearchHeroOpen,
        closeMillis = MotionTokens.Transition.SearchHeroClose,
        stiffness = MotionTokens.Spring.GentleStiffness,
        damping = MotionTokens.Spring.GentleDamping,
        resizeMode = ResizeMode.RemeasureToBounds,
        zIndexInOverlay = 1f,
    )
    private val ImageHero = HeroSpec(
        openMillis = MotionTokens.Transition.WallpaperHero,
        closeMillis = MotionTokens.Transition.WallpaperHero,
        stiffness = MotionTokens.Spring.GentleStiffness,
        damping = MotionTokens.Spring.GentleDamping,
        resizeMode = ResizeMode.scaleToBounds(ContentScale.Crop),
        zIndexInOverlay = 1f,
    )
    private val CollectionHero = HeroSpec(
        openMillis = MotionTokens.Transition.WallpaperHero,
        closeMillis = MotionTokens.Transition.WallpaperHero,
        stiffness = MotionTokens.Spring.ExpressiveStiffness,
        damping = MotionTokens.Spring.GentleDamping,
        resizeMode = ResizeMode.scaleToBounds(ContentScale.Crop),
        zIndexInOverlay = 1f,
    )
    private val ContainerHero = HeroSpec(
        openMillis = MotionTokens.Duration.Medium,
        closeMillis = MotionTokens.Duration.Medium,
        stiffness = MotionTokens.Spring.ExpressiveStiffness,
        damping = MotionTokens.Spring.ResponsiveDamping,
        resizeMode = ResizeMode.RemeasureToBounds,
        zIndexInOverlay = 1f,
    )
}

/**
 * Shared element: the same visual (typically an image) on two screens, animated between the
 * two bounds. Corner radius morphs from [counterpartCornerRadius] to [cornerRadius] while this side
 * becomes visible; content scaling (crop) is the caller's job through `ContentScale`.
 *
 * Without a [MotionSharedLayout], without a visibility scope, or without a counterpart on the other
 * screen the modifier simply renders the element normally: nothing is left orphaned in the overlay.
 *
 * @param key identity shared by both sides. Must be unique per element.
 * @param cornerRadius corner radius of this side at rest.
 * @param counterpartCornerRadius corner radius of the other side, used while this side is not visible.
 */
@Composable
public fun Modifier.heroElement(
    key: Any,
    spec: HeroSpec = MotionTransitions.wallpaperHero(),
    cornerRadius: Dp = 0.dp,
    counterpartCornerRadius: Dp = cornerRadius,
    sharedScope: SharedTransitionScope? = LocalSharedTransitionScope.current,
    visibilityScope: AnimatedVisibilityScope? = LocalHeroVisibilityScope.current,
): Modifier {
    if (sharedScope == null || visibilityScope == null) return clipTo(cornerRadius)
    val parameters = spec.resolve(isReducedMotion())
    val state = with(sharedScope) { rememberSharedContentState(key) }
    val shared = with(sharedScope) {
        sharedElement(
            sharedContentState = state,
            animatedVisibilityScope = visibilityScope,
            boundsTransform = parameters.boundsTransform,
            zIndexInOverlay = spec.zIndexInOverlay,
        )
    }
    return shared.then(heroCorner(visibilityScope, parameters, cornerRadius, counterpartCornerRadius))
}

/**
 * Shared bounds: a container (search bar, card, compact control) whose bounds morph into
 * another container while the contents inside crossfade (container transform).
 *
 * Apply it *before* `background`/`clip`/`border` modifiers so the morphing corner radius clips them.
 * Same fallback rules as [heroElement].
 *
 * @param resizeMode overrides [HeroSpec.resizeMode].
 */
@Composable
public fun Modifier.heroBounds(
    key: Any,
    spec: HeroSpec = MotionTransitions.containerHero(),
    cornerRadius: Dp = 0.dp,
    counterpartCornerRadius: Dp = cornerRadius,
    resizeMode: ResizeMode = spec.resizeMode,
    sharedScope: SharedTransitionScope? = LocalSharedTransitionScope.current,
    visibilityScope: AnimatedVisibilityScope? = LocalHeroVisibilityScope.current,
): Modifier {
    if (sharedScope == null || visibilityScope == null) return clipTo(cornerRadius)
    val parameters = spec.resolve(isReducedMotion())
    val state = with(sharedScope) { rememberSharedContentState(key) }
    val shared = with(sharedScope) {
        sharedBounds(
            sharedContentState = state,
            animatedVisibilityScope = visibilityScope,
            enter = parameters.enter,
            exit = parameters.exit,
            boundsTransform = parameters.boundsTransform,
            resizeMode = resizeMode,
            zIndexInOverlay = spec.zIndexInOverlay,
        )
    }
    return shared.then(heroCorner(visibilityScope, parameters, cornerRadius, counterpartCornerRadius))
}

@Composable
private fun heroCorner(
    visibilityScope: AnimatedVisibilityScope,
    parameters: HeroParameters,
    cornerRadius: Dp,
    counterpartCornerRadius: Dp,
): Modifier {
    if (cornerRadius == counterpartCornerRadius) return Modifier.clipTo(cornerRadius)
    val corner = visibilityScope.transition.animateDp(
        transitionSpec = { tween(parameters.cornerMillis, 0, MotionTokens.Easing.Emphasized) },
        label = "heroCorner",
    ) { state -> if (state == EnterExitState.Visible) cornerRadius else counterpartCornerRadius }
    return remember(corner) {
        Modifier.graphicsLayer {
            shape = RoundedCornerShape(corner.value.toPx())
            clip = true
        }
    }
}

private fun Modifier.clipTo(radius: Dp): Modifier =
    if (radius.value <= 0f) this else clip(RoundedCornerShape(radius))
