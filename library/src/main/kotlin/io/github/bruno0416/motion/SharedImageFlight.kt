// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlin.math.abs
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.lerp
import kotlin.math.max

/**
 * Bounds of shared images by key, in root coordinates, and which key is currently in flight.
 *
 * A grid tile publishes its bounds with [sharedImageAnchor]; the viewer reads [boundsOf] to know
 * where to fly to. Provided by [MotionSharedLayout] through [LocalSharedImageRegistry].
 */
@Stable
public class SharedImageRegistry {
    private val bounds: SnapshotStateMap<Any, Rect> = mutableStateMapOf()

    /** The last published bounds of [key] in root coordinates, or `null` when it is not on screen. */
    public fun boundsOf(key: Any): Rect? = bounds[key]

    /** The key whose anchors draw nothing because the viewer shows that picture, or `null`. */
    public var inFlight: Any? by mutableStateOf(null)

    /** The anchor instance that last published each key; only that one may withdraw it. */
    private val owners: HashMap<Any, Any> = HashMap()

    /** Publishes [rect] as the bounds of [key], on behalf of the anchor instance [owner]. */
    internal fun update(key: Any, rect: Rect, owner: Any) {
        owners[key] = owner
        if (bounds[key] != rect) bounds[key] = rect
    }

    /**
     * Withdraws [key] if [owner] is still the anchor that published it. A tile that leaves the
     * screen while a new instance of the same tile has already published (a scene re-entering
     * composition in the frame the old one is disposed, often at the very same bounds) must not
     * erase the new instance's bounds.
     */
    internal fun remove(key: Any, owner: Any) {
        if (owners[key] === owner) {
            owners.remove(key)
            bounds.remove(key)
        }
    }
}

/** The enclosing [SharedImageRegistry] provided by [MotionSharedLayout], or `null` outside one. */
public val LocalSharedImageRegistry: ProvidableCompositionLocal<SharedImageRegistry?> =
    compositionLocalOf { null }

/**
 * Marks a grid tile picture as the source/target of a [sharedImageFlight]: publishes its bounds in
 * root coordinates on every placement and draws nothing (alpha 0, read in the layer so it does not
 * recompose) while the registry's [SharedImageRegistry.inFlight] equals [key]. A no-op outside a
 * [MotionSharedLayout]. Apply it after the clip of the tile so the published bounds are the tile's.
 */
@Composable
public fun Modifier.sharedImageAnchor(key: Any): Modifier {
    val registry = LocalSharedImageRegistry.current ?: return this
    val owner = remember(registry, key) { Any() }
    DisposableEffect(registry, key) {
        onDispose { registry.remove(key, owner) }
    }
    return this
        .onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) registry.update(key, coordinates.boundsInRoot(), owner)
        }
        .graphicsLayer { alpha = if (registry.inFlight == key) 0f else 1f }
}

/**
 * Where and how the picture is drawn at one instant of the flight.
 *
 * It is expressed for a layer with `transformOrigin = (0, 0)` that covers the viewport: apply
 * [scale] and [translation] (px, relative to the layer's untransformed position), clip to
 * [clipRect] with [cornerRadius] (both in the layer's LOCAL, untransformed coordinates) and draw at
 * [alpha].
 */
public class FlightFrame internal constructor(
    /** Uniform scale. */
    public val scale: Float,
    /** Translation in px applied after [scale] about the layer origin. */
    public val translation: Offset,
    /** Clip in the layer's local coordinates. */
    public val clipRect: Rect,
    /** Corner radius in local px. */
    public val cornerRadius: Float,
    /** Layer alpha. */
    public val alpha: Float,
) {
    /** Maps a local rectangle to root coordinates (for tests and callers). */
    public fun toRoot(local: Rect, viewportOrigin: Offset): Rect = Rect(
        viewportOrigin + translation + local.topLeft * scale,
        viewportOrigin + translation + local.bottomRight * scale,
    )
}

/** Pure geometry of the flight between the viewer's fitted picture and a grid tile. */
public object SharedImageFlightMath {
    /** Scale of the whole fallback (no target): the picture shrinks to this factor. */
    public const val FallbackScale: Float = 0.85f

    /**
     * Frame at [progress] (`0` = viewer open, `1` = at the tile).
     *
     * All rectangles are in root coordinates; [fitted] is the picture fitted in the viewport and
     * [target] the tile. `R(p) = lerp(fitted, target, p)` is the visible window; the picture is
     * uniformly scaled by `lerp(1, max(Tw/Fw, Th/Fh), p)` (crop: it always covers the window) and
     * centred on it. The clip is [R(p)] expressed in local coordinates with corner radius
     * `lerp(0, targetCornerPx, p)`.
     *
     * At `progress == 0` the frame is the identity: scale 1, translation zero, alpha 1 and the
     * clip is [fitted] in local coordinates. Callers must disable clipping at progress 0 (the
     * [sharedImageFlight] modifier does) so letterbox areas and a zoomed picture are untouched.
     *
     * Without a [target] (tile scrolled away or not composed) the picture stays centred, scales to
     * `lerp(1, 0.85, p)` and fades with `1 - p`: no invented coordinates.
     *
     * @param viewportOrigin position of the layer (the viewer) in root coordinates.
     */
    public fun frame(
        fitted: Rect,
        target: Rect?,
        progress: Float,
        targetCornerPx: Float,
        viewportOrigin: Offset = Offset.Zero,
    ): FlightFrame {
        val p = progress.coerceIn(0f, 1f)
        val fw = fitted.width.coerceAtLeast(1f)
        val fh = fitted.height.coerceAtLeast(1f)
        val window: Rect
        val scale: Float
        val alpha: Float
        if (target != null) {
            window = Rect(
                lerp(fitted.left, target.left, p),
                lerp(fitted.top, target.top, p),
                lerp(fitted.right, target.right, p),
                lerp(fitted.bottom, target.bottom, p),
            )
            scale = lerp(1f, max(target.width / fw, target.height / fh), p)
            alpha = 1f
        } else {
            scale = lerp(1f, FallbackScale, p)
            window = Rect(
                fitted.center.x - fw * scale / 2f,
                fitted.center.y - fh * scale / 2f,
                fitted.center.x + fw * scale / 2f,
                fitted.center.y + fh * scale / 2f,
            )
            alpha = 1f - p
        }
        val localFittedCentre = fitted.center - viewportOrigin
        val translation = window.center - viewportOrigin - localFittedCentre * scale
        val clip = Rect(
            (window.left - viewportOrigin.x - translation.x) / scale,
            (window.top - viewportOrigin.y - translation.y) / scale,
            (window.right - viewportOrigin.x - translation.x) / scale,
            (window.bottom - viewportOrigin.y - translation.y) / scale,
        )
        return FlightFrame(
            scale = scale,
            translation = translation,
            clipRect = clip,
            cornerRadius = lerp(0f, targetCornerPx, p) / scale,
            alpha = alpha,
        )
    }

    /** Reduced-motion frame: the viewer does not move, it only fades with `1 - progress`. */
    public fun crossfade(progress: Float): FlightFrame = FlightFrame(
        scale = 1f,
        translation = Offset.Zero,
        clipRect = Rect(Offset.Zero, Size(Float.MAX_VALUE / 4, Float.MAX_VALUE / 4)),
        cornerRadius = 0f,
        alpha = 1f - progress.coerceIn(0f, 1f),
    )
}

private class FlightClipShape(val rect: Rect, val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(rect, CornerRadius(corner)))
}

/**
 * Applies the [SharedImageFlightMath] frame to the full-viewport viewer: a `graphicsLayer` (scale,
 * translation, rounded clip, alpha) whose lambdas are read in the layer block, so a flight never
 * recomposes. The modifier measures its own position in root to turn the root rectangles into local
 * ones.
 *
 * @param fitted the picture fitted in the viewport, root coordinates.
 * @param target the tile bounds in root coordinates, `null` when not visible (fallback frame).
 * @param progress `0` open, `1` at the tile, see [rememberViewerTransitionProgress].
 * @param targetCornerRadius corner radius of the tile.
 * @param crossfade reduced motion: no geometry, the viewer only fades.
 */
@Composable
public fun Modifier.sharedImageFlight(
    fitted: () -> Rect,
    target: () -> Rect?,
    progress: () -> Float,
    targetCornerRadius: Dp,
    crossfade: Boolean = false,
): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) {
                val position = coordinates.positionInRoot()
                if (position != origin) origin = position
            }
        }
        .graphicsLayer {
            val p = progress().coerceIn(0f, 1f)
            if (p <= 0f) return@graphicsLayer
            val frame = if (crossfade) {
                SharedImageFlightMath.crossfade(p)
            } else {
                SharedImageFlightMath.frame(fitted(), target(), p, targetCornerRadius.toPx(), origin)
            }
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = frame.scale
            scaleY = frame.scale
            translationX = frame.translation.x
            translationY = frame.translation.y
            alpha = frame.alpha
            if (!crossfade) {
                shape = FlightClipShape(frame.clipRect, frame.cornerRadius)
                clip = true
            }
        }
}

/**
 * Progress of a viewer's navigation transition: `0` = fully open, `1` = at the source tile.
 *
 * [value] is what geometry and scrim should use; read it in a layer/draw lambda.
 */
@Stable
public class ViewerTransitionProgress internal constructor(
    private val linearState: State<Float>,
    private val visual: Animatable<Float, AnimationVector1D>,
    private val gestureProgress: () -> Float?,
    private val isSettled: () -> Boolean,
    private val isReturning: () -> Boolean,
) {
    private var latchedGesture: Boolean = false

    /** Linear progress and visual value when the gesture was released toward the tile. */
    private var releasedLinear: Float = Float.NaN
    private var releasedVisual: Float = Float.NaN

    /** Linear progress over the navigation transition. */
    public val linear: Float get() = linearState.value

    /** True while a back gesture, its cancel or its commit drives the flight. */
    public val gestureDriven: Boolean
        get() {
            update()
            return latchedGesture
        }

    /**
     * What geometry, chrome and scrim use (`0` open, `1` at the tile):
     * - while a back gesture is held: the gesture progress itself; a jump in the system's progress
     *   (it drops to 0 when the finger moves back toward the edge) is animated with the cancel
     *   spring instead of snapping;
     * - when it is cancelled: a spring from the current value and velocity back to `0`;
     * - when it is committed: an emphasized continuation from the current value to `1`, timed by
     *   the navigation transition so it lands exactly when navigation ends;
     * - for a programmatic open or close: the emphasized curve.
     */
    public val value: Float
        get() {
            update()
            val raw = linearState.value
            return when {
                !latchedGesture -> MotionTokens.Easing.Emphasized.transform(raw)
                gestureProgress() != null || isReturning() -> visual.value.coerceIn(0f, 1f)
                else -> {
                    if (releasedLinear.isNaN()) {
                        releasedLinear = raw
                        releasedVisual = visual.value.coerceIn(0f, 1f)
                    }
                    ViewerProgressMath.afterRelease(raw, releasedLinear, releasedVisual)
                }
            }
        }

    private fun update() {
        if (gestureProgress() != null) {
            latchedGesture = true
            releasedLinear = Float.NaN
        } else if (latchedGesture && isSettled() && !visual.isRunning &&
            (visual.value <= 0f || (!isReturning() && linearState.value >= 1f))
        ) {
            // The gesture stays in charge until the cancel spring has brought the visual back to 0,
            // or the exit has really finished. The navigation transition alone is not enough: when
            // the platform reported no progress, a cancel snaps it through settled states while
            // the visual is still away from 0.
            latchedGesture = false
            releasedLinear = Float.NaN
        }
    }
}

/** Pure mapping of a released back gesture's remaining progress (unit-tested). */
public object ViewerProgressMath {
    private const val Epsilon = 1e-4f

    /**
     * Visual progress after a gesture released toward the tile: [linear] is the navigation
     * transition's own progress, which runs from [releasedLinear] to `1`; the result starts at
     * [releasedVisual] (what was on screen at release, so there is no jump), picks up speed without a
     * first-frame leap, and settles gently ([MotionTokens.Easing.Emphasized]); it is exactly `1` when
     * the transition ends. A [linear] below [releasedLinear] holds [releasedVisual].
     */
    public fun afterRelease(linear: Float, releasedLinear: Float, releasedVisual: Float = releasedLinear): Float {
        val from = releasedLinear.coerceIn(0f, 1f)
        val start = releasedVisual.coerceIn(0f, 1f)
        val p = linear.coerceIn(0f, 1f)
        if (p <= from) return start
        val span = 1f - from
        if (span < Epsilon) return 1f
        return start + (1f - start) * MotionTokens.Easing.Emphasized.transform((p - from) / span)
    }

    /**
     * Gesture progress [progress] mapped onto the remaining way from [base], the visual value on
     * screen when real progress started to arrive after a peek: `0` gives [base] (no jump), `1`
     * gives `1`, and the mapping is monotonic, so the finger keeps full control from there.
     */
    public fun handoff(progress: Float, base: Float): Float {
        val b = base.coerceIn(0f, 1f)
        return b + (1f - b) * progress.coerceIn(0f, 1f)
    }
}

/**
 * The viewer's flight progress from its [visibilityScope] (the Navigation 3 entry scope).
 *
 * The underlying animation is a LINEAR tween of [MotionTokens.Transition.ViewerFlight], so a
 * seeked predictive back maps the gesture 1:1 to geometry. After the gesture is released the
 * navigation finishes the same transition from where it was (the remaining fraction of the
 * tween), and [ViewerTransitionProgress.value] maps that remainder with a decelerating curve that
 * starts at the released progress ([ViewerProgressMath.afterRelease]); a programmatic open or close
 * uses the emphasized curve. The caller reports the held gesture's progress through [gestureProgress] (`null` when no gesture
 * is held), for example from the navigation event dispatcher's transition state; `Transition.isSeeking`
 * is a restricted API. Under reduced motion the tween is the short
 * reduced-hero duration and callers should pass `crossfade = true` to [sharedImageFlight].
 *
 * With a `null` scope the progress is always 0 (viewer open).
 */
@Composable
public fun rememberViewerTransitionProgress(
    visibilityScope: AnimatedVisibilityScope?,
    gestureProgress: () -> Float? = { null },
): ViewerTransitionProgress {
    val gesture by rememberUpdatedState(gestureProgress)
    val reduced = isReducedMotion()
    val millis = if (reduced) MotionTokens.Transition.ReducedHero else MotionTokens.Transition.ViewerFlight
    val transition = visibilityScope?.transition
    val linear: State<Float> = if (transition == null) {
        remember { mutableStateOf(0f) }
    } else {
        transition.animateFloat(
            transitionSpec = { tween(millis, 0, LinearEasing) },
            label = "viewerFlight",
        ) { state -> if (state == EnterExitState.Visible) 0f else 1f }
    }
    val visual = remember { Animatable(0f) }
    val progress = remember(linear, transition, visual) {
        ViewerTransitionProgress(
            linearState = linear,
            visual = visual,
            gestureProgress = { if (transition == null) null else gesture() },
            isSettled = { transition == null || transition.currentState == transition.targetState },
            isReturning = { transition != null && transition.targetState == EnterExitState.Visible },
        )
    }
    if (transition != null) {
        val cancel = if (reduced) {
            spring<Float>(dampingRatio = 1f, stiffness = MotionTokens.Spring.ReducedMinStiffness)
        } else {
            spring(dampingRatio = MotionTokens.Spring.ResponsiveDamping, stiffness = MotionTokens.Spring.ResponsiveStiffness)
        }
        val peekSpec = tween<Float>(
            durationMillis = if (reduced) MotionTokens.Transition.ReducedHero else MotionTokens.Transition.GesturePeek,
            easing = MotionTokens.Easing.EmphasizedDecelerate,
        )
        LaunchedEffect(transition, visual) {
            // Held gesture: follow its progress. If it reports no progress at all for
            // GestureProgressTimeout, peek toward the target instead; real progress arriving later
            // takes over from the value on screen. Released and returning (cancelled): spring to 0
            // from the current value and velocity. Anything else leaves the visual alone.
            val fallback = GestureProgressFallback()
            var peekJob: Job? = null
            fun endGesture() {
                peekJob?.cancel()
                peekJob = null
                fallback.reset()
            }
            snapshotFlow {
                gesture() ?: if (progress.gestureDriven && transition.targetState == EnterExitState.Visible) CancelTarget else null
            }.collectLatest { target ->
                when (target) {
                    null -> endGesture()
                    CancelTarget -> {
                        endGesture()
                        visual.animateTo(0f, cancel)
                    }
                    else -> {
                        val p = target.coerceIn(0f, 1f)
                        if (fallback.onProgress(p, visual.value)) peekJob?.cancel()
                        if (!fallback.sawProgress) {
                            if (peekJob == null) {
                                peekJob = launch {
                                    delay(MotionTokens.Transition.GestureProgressTimeout.toLong())
                                    if (fallback.shouldPeek(gestureHeld = gesture() != null)) {
                                        fallback.markPeeked()
                                        visual.animateTo(MotionTokens.Transition.GesturePeekProgress, peekSpec)
                                    }
                                }
                            }
                        } else {
                            val to = fallback.visualTarget(p)
                            // The platform drops the progress to 0 when the finger moves back toward
                            // the edge: a jump that large returns like a cancel instead of snapping.
                            if (isProgressJump(to, visual.value)) visual.animateTo(to, cancel) else visual.snapTo(to)
                        }
                    }
                }
            }
        }
    }
    return progress
}

/** A change in gesture progress larger than this in one event is a jump, not finger movement. */
internal const val JumpThreshold: Float = 0.15f

/** Whether moving the visual from [current] to [target] is a jump (animated) rather than finger movement (snapped). */
internal fun isProgressJump(target: Float, current: Float): Boolean = abs(target - current) > JumpThreshold

/**
 * The pure decision state of the "held back gesture without progress" fallback, per gesture.
 *
 * Some system gesture handlers report start, cancel and commit but keep the progress at 0. The
 * fallback is decided by behaviour only (never by manufacturer or OS version): while no positive
 * progress has been seen, a timer may [markPeeked] the gesture and play a peek; once real progress
 * arrives it takes over from the value on screen ([visualTarget] uses [ViewerProgressMath.handoff]).
 */
internal class GestureProgressFallback {
    /** Whether the current gesture has reported a positive progress. */
    var sawProgress: Boolean = false
        private set

    /** Whether the peek was played for the current gesture. */
    var peeked: Boolean = false
        private set

    /** Visual value on screen when real progress started to arrive after a peek. */
    private var base: Float = 0f

    /** Forgets the gesture (it ended, was cancelled or committed). */
    fun reset() {
        sawProgress = false
        peeked = false
    }

    /**
     * Records a progress event ([progress] already clamped to 0..1) while [visualValue] is on
     * screen. Returns `true` when this is the first positive progress of the gesture: the caller
     * cancels a pending peek.
     */
    fun onProgress(progress: Float, visualValue: Float): Boolean {
        if (sawProgress || progress <= 0f) return false
        sawProgress = true
        if (peeked) base = visualValue
        return true
    }

    /** After the timeout: peek only if no progress arrived and the gesture is still held. */
    fun shouldPeek(gestureHeld: Boolean): Boolean = !sawProgress && gestureHeld

    /** The peek was started. */
    fun markPeeked() {
        peeked = true
    }

    /** Visual value for a real [progress]: the progress itself, or the handoff from the peek. */
    fun visualTarget(progress: Float): Float = if (peeked) ViewerProgressMath.handoff(progress, base) else progress
}

/** Marker for "the gesture was cancelled": not a valid progress. */
private const val CancelTarget: Float = -1f
