# API guide

Expressive, interruptible, reduced-motion-aware animation helpers for Jetpack Compose, composed
from Compose's own primitives (`SharedTransitionLayout`, `AnimatedContent`, `AnimatedVisibility`,
`Animatable`, `animate*AsState`, `InfiniteTransition`, springs and tweens). There is no parallel
animation engine.

- Module: `:motion` (directory `library/`), coordinates `io.github.bruno0416:motion`, namespace and
  package `io.github.bruno0416.motion`, minSdk 23.
- Dependencies: Compose animation and foundation (`api`; `PagerState` appears in `selectionPosition`), ui, activity-compose, lifecycle-runtime-compose.
  **No Material, no Navigation 3, no icon set.** Navigation transitions are plain `ContentTransform`s.
- `explicitApi()` is on; every public symbol has KDoc.
- Values come from `MotionTokens` (Material 3 motion guidance). No call site hard-codes a duration.
- Dev-only demo app: `:playground` (no network, locally drawn gradients). Preset details: [presets.md](presets.md).

## Concepts

| Concept | What it is |
|---|---|
| `MotionTokens` | Raw values: durations, reduced durations, transition budgets, springs, easings, scales. |
| `MotionPreset` | Named intent: Expressive, Smooth, Gentle, Snappy, Emphasized, Standard, Subtle. |
| `MotionSpec` | The resolved *spatial* (movement, size, shape) and *effects* (alpha, colour) specs of a preset, normal or reduced. |
| `MotionRole` / `MotionRoleSpec` | Semantic intent (Press, Selection, Enter, Exit, Spatial, Emphasized, Playful, Gesture) resolved to spatial and effects specs; see [Motion roles](#motion-roles). |
| `MotionScheme` / `LocalMotion` | Ambient default preset (Smooth). Zero configuration needed. |
| Reduced motion | `LocalReducedMotion` override, else `Settings.Global.ANIMATOR_DURATION_SCALE == 0`. |
| Hero | A shared element (`heroElement`) or shared bounds (`heroBounds`) between two screens. |
| `MotionNavigation` | Fade through, shared axis X/Y/Z and predictive pop as `ContentTransform`s. |
| `SelectionMotion` | A selection that can sit between segments (tabs, segmented controls): position, indicator span, per-segment weight, settle springs. |

Rules every helper follows: animations are interruptible and reversible (state targets, `Animatable`,
transitions; never blocking `delay` chains); touch feedback starts on the down event; visuals may
continue after input without blocking it; only spatial springs overshoot (the Expressive preset and
the Selection, Spatial, Emphasized, Playful and Gesture roles), never alpha, colour or progress.

## Quick start

A three-line hero (image thumbnail to fullscreen). Compiles against the library:

```kotlin
MotionSharedLayout {                                              // 1. once, above the screen switch
    AnimatedContent(selected) { id ->                             //    your own switch / NavDisplay entry
        ProvideHeroVisibility(this) {                             // 2. hand over the AnimatedContentScope
            Box(Modifier.heroElement("img-$id", cornerRadius = 12.dp, counterpartCornerRadius = 0.dp)) // 3.
        }
    }
}
```

Both sides use the same key. Use `cornerRadius` for the side you are on and `counterpartCornerRadius`
for the other side; the corner morphs while the side becomes visible. Cropping is the caller's
`ContentScale`.

Other everyday helpers:

```kotlin
Modifier.pressFeedback()                       // scale 0.96, spring, starts on touch down
Modifier.popOnChange(isFavourite)              // short pop when the key changes
AnimatedSelection(selected, { Filled() }, { Regular() })
ExpandCollapse(visible = expanded) { Details() }
Modifier.staggerReveal(index, count)           // 160 ms total spread, 0 under reduced motion
Modifier.shimmer(highlight = Color.White.copy(alpha = 0.4f), visible = loading)
SkeletonCrossfade(isLoading, skeleton = { Skeleton() }) { Content() }
```

## Presets

| Preset | Spatial | Effects | Use for |
|---|---|---|---|
| Expressive | spring 700 / 0.75 | tween 300 ms | playful feedback with a small overshoot |
| Smooth (default) | spring 1400 / 0.9 | tween 150 ms | most UI |
| Gentle | spring 380 / 0.9 | tween 300 ms | large, calm movement |
| Snappy | spring 1600 / 1.0 | tween 150 ms | immediate, no overshoot |
| Emphasized | tween 450 ms, emphasized easing | tween 300 ms | entrance of large surfaces |
| Standard | tween 300 ms, standard easing | tween 150 ms | duration-based default |
| Subtle | tween 150 ms | tween 150 ms | small, quiet changes |

Effects always use the standard easing and never overshoot.

Tokens:

| Token | Default | Reduced |
|---|---|---|
| duration instant / short / medium / long / extended | 50 / 150 / 300 / 450 / 600 ms | 0 / 100 / 150 / 200 / 200 ms |
| search-hero-open / -close | 350 / 300 ms | 150 ms (crossfade) |
| image hero (`Transition.WallpaperHero`, historical name) | 400 ms | 150 ms (crossfade) |
| viewer-flight (`Transition.ViewerFlight`: viewer open/close, remainder after a released back) | 300 ms | 150 ms (crossfade) |
| content-stagger | 160 ms | 0 |
| shimmer cycle | 1400 ms | no shimmer |
| springs responsive / gentle / expressive / snappy (stiffness) | 1400 / 380 / 700 / 1600 | 1400 / 1400 / 1400 / 1600 |
| springs (damping ratio) | 0.9 / 0.9 / 0.75 / 1.0 | all 1.0 |
| hero phases (audit) | outgoing 150 ms, then incoming 200 ms | n/a |
| predictive back | scale 0.9, corner 28 dp | kept (it follows the finger) |
| menu panel open / close (`Duration.MenuOpen` / `MenuClose`, `Easing.MenuEnter` / `MenuExit`) | 300 / 250 ms | 100 ms fade (`ReducedDuration.MenuFade`) |
| menu clip reveal open / close (`Duration.MenuRevealOpen` / `MenuRevealClose`, `Easing.MenuStandard`) | 240 / 200 ms | none (snaps) |
| menu content fade (`Transition.MenuContentFadeFraction`) | first 35 % of the open / close | 100 ms fade |
| menu item corner and colour morph (`Duration.MenuItemMorph`, `Easing.MenuStandard`) | 200 ms | caller's choice |
| disclosure indicator springs (`Spring.Disclosure*`) | open 650 / 0.94, close 420 / 1.0 | snaps |
| role springs (`Spring.Press*`, `Spatial*`, `Emphasized*`, `Playful*`, `Gesture*`) and `Duration.Exit` (200 ms) | see [Motion roles](#motion-roles) | spatial snaps, effects 100 ms |

## Motion roles

A preset says *how* something moves; a `MotionRole` says *why* it moves. Pick the role from the
reason a value changes, then take the role's **spatial** spec for offset, scale, size and corner
radius, or its **effects** spec for alpha, colour and progress (Material's spatial/effects split).

```kotlin
val press = rememberMotionRole(MotionRole.Press)          // composable, follows isReducedMotion()
val same = MotionRoleSpec.of(MotionRole.Press, reducedMotion = false)  // pure, cached
animateDpAsState(target, press.spatial())                   // movement, size, scale, corners
animateColorAsState(target, rememberMotionRole(MotionRole.Selection).effects())  // never overshoots
```

| Role | Spatial | Effects | Use for |
|---|---|---|---|
| `Press` | spring 4000 / 1.0 (104 ms) | spring 3800 / 1.0 (107 ms) | touch-down and release of cards, tiles, buttons, chips (default of `pressFeedback`) |
| `Selection` | spring 700 / 0.75 (252 ms, 2.8 % overshoot) | spring 1600 / 1.0 (165 ms) | a control changing state: chips, segments, tabs, switches, shape morphs |
| `Enter` | tween 300 ms, emphasized decelerate | tween 150 ms, standard decelerate | content appearing: sheets, notices, bars, inserted list items |
| `Exit` | tween 200 ms, emphasized accelerate | tween 150 ms, standard accelerate | content leaving, removed list items |
| `Spatial` | spring 500 / 0.85 (276 ms, 0.6 %) | spring 1600 / 1.0 (165 ms) | layout moves: list placement, expand/collapse |
| `Emphasized` | spring 350 / 0.8 (341 ms, 1.5 %) | spring 800 / 1.0 (234 ms) | large, important surfaces |
| `Playful` | spring 500 / 0.7 (315 ms, 4.6 %) | spring 1600 / 1.0 (165 ms) | celebratory feedback |
| `Gesture` | spring 800 / 0.85 (218 ms, 0.6 %) | spring 1600 / 1.0 (165 ms) | settling a value the finger let go of (velocity-friendly) |

Times are how long a unit change takes to settle as Compose computes it (`getDurationNanos`), and
the overshoot is the peak above the target, both measured by `MotionRolesTest`.

Rules the roles guarantee (pinned by `MotionRolesTest`):

- **Effects never overshoot**, in every role: they are built only from critically damped springs
  (the damping ratio is not a parameter) or tweens whose easing stays within 0..1.
- **Only spatial specs overshoot**, moderately (damping 0.7 to 0.85, peak under 6 %). `Press`,
  `Enter` and `Exit` never overshoot. `spatialOvershoots` tells which do.
- Press settles in 70 to 120 ms, selection in 150 to 280 ms, spatial/gesture/enter moves in 200 to
  350 ms; exits are shorter than entrances.
- **Reduced motion** (`isReducedMotion()`: `LocalReducedMotion`, else
  `ANIMATOR_DURATION_SCALE == 0`): every spatial spec is `snap()`, every effects spec a 100 ms fade
  (`ReducedDuration.Short`); with the system scale at 0 Compose also finishes those fades at once.

Role-based overloads: `animateShape(radius, role)` (radius never below zero),
`ExpandCollapse(visible, role)` (size with the role's spatial spec, fade with its effects spec),
`MotionDefaults.itemMotion(reduced, placement)` / `rememberItemMotion(placement)` (fade in with
`Enter` effects, placement with the role's spatial spec at a pixel threshold, fade out with `Exit`
effects). The preset-based APIs are unchanged.

## Shared transitions

- `MotionSharedLayout` wraps `SharedTransitionLayout` and publishes the scope in `LocalSharedTransitionScope`.
- `ProvideHeroVisibility(scope)` publishes the `AnimatedVisibilityScope` in `LocalHeroVisibilityScope`.
  With Navigation 3 pass the entry's `AnimatedContentScope` (the same one `NavDisplay` gives its content).
- `heroElement` (`sharedElement`): the same visual on both screens (images).
- `heroBounds` (`sharedBounds`): a container whose bounds morph while contents crossfade. Put it
  *before* `background`/`border` so the morphing corner clips them.
- A grid tile flying into a fullscreen *viewer* that supports a seekable predictive back is better
  served by [`SharedImageFlight`](#sharedimageflight-tile-to-viewer): a `sharedElement` draws only the
  target side during a pop, and a `heroBounds` stand-in forces a surface swap whose content depends
  on which image layers have loaded. `heroBounds` remains the right tool for containers (search bar,
  cards).
- Presets, `MotionTransitions.searchHero() / wallpaperHero() / collectionHero() / containerHero()`,
  return a `HeroSpec` (durations, spring, resize mode, overlay z index). Build your own with
  `HeroSpec(...)`. `HeroSpec.resolve(reduced)` returns the pure `HeroParameters` (testable).
- Chained phases: the outgoing content fades for 150 ms while the bounds spring starts, the incoming
  content fades in after 150 ms for the rest of the open duration (350 = 150 + 200).
- Safe fallbacks: without a `MotionSharedLayout`, without a visibility scope, or without a counterpart
  the modifiers render a normal element (only the static corner clip is applied). Compose removes an
  unmatched element from the overlay when its screen leaves, so nothing is left orphaned.
- Rapid navigation and back mid-flight use Compose's own interruption: the bounds animation retargets
  from the current bounds (covered by the instrumented tests).
- Reduced motion: bounds snap, both contents crossfade for 150 ms.

Because the overlay clip comes from the library's per-side corner animation, avoid adding your own
`clip` with a different radius to the hero node.

## Navigation motion

```kotlin
// AnimatedContent
AnimatedContent(page, transitionSpec = { MotionNavigation.sharedAxis(SharedAxis.X, forward = true, reducedMotion) })

// Navigation 3 (pseudocode of the call site; the library does not depend on navigation3)
NavDisplay(
    backStack = backStack,
    transitionSpec = { MotionNavigation.sharedAxisX(forward = true, reducedMotion) },
    popTransitionSpec = { MotionNavigation.sharedAxisX(forward = false, reducedMotion) },
    predictivePopTransitionSpec = { MotionNavigation.predictivePop(reducedMotion) },
)
```

The builders are not composable (the lambdas of `NavDisplay` are not): read
`val reducedMotion = isReducedMotion()` once in the caller. Under reduced motion they return a 150 ms
crossfade. Z axis pops draw the leaving screen on top (`targetContentZIndex = -1f`).

## Predictive back

- `Modifier.predictiveBackScale(progress: () -> Float)` applies scale 1 to 0.9 and corners 0 to 28 dp in the layer block (no recomposition).
- `PredictiveBackScale(onBack) { ... }` wires `PredictiveBackHandler`, previews the gesture and calls
  `onBack` on commit; a cancelled gesture springs back (Snappy). Activity-level and `NavDisplay`
  back animations are the system's and are not restyled.

## Other components

| API | Notes |
|---|---|
| `pressFeedback(enabled, pressedScale = 0.96, preset = null, onPressedChange)` | Observes the Initial pass, never consumes, releases on cancel or scroll takeover. `preset = null` uses the `Press` role (critically damped, 104 ms); pass a preset to override. |
| `pressFeedback(interactionSource, pressedScale = 0.96, preset = null)` | Follows the clickable's `PressInteraction` (delayed while a scroll may start, not emitted when a child handles the touch). Use on items of scrolling grids. |
| `popOnChange(key, peakScale = 1.2)` | Skips the first composition; interrupted by a new change; no-op when reduced. |
| `AnimatedSelection` | Crossfade + 0.8 scale between two contents; fade only when reduced. |
| `ExpandCollapse`, `ExpandCollapse(visible, role)` | `AnimatedVisibility` with expand/shrink and fade. |
| `animateShape(radius)`, `animateShape(radius, role)` | Animated `RoundedCornerShape`. |
| `animateProgress(target)` | Smooths determinate progress (Gentle effects). |
| `animateEffect(target)` | Float effects (rotation, alpha). |
| `MotionDefaults.itemPlacementSpec`, `rememberItemMotion()`, `rememberItemMotion(placement)`, `LazyItemScope.motionItem()` | `animateItem` presets for lists and grids (the role overload: see [Motion roles](#motion-roles)). |
| `MotionStagger.delayMillis`, `Modifier.staggerReveal` | Last item starts after 160 ms; fades in 150 ms; interruptible. |
| `ShimmerHost`, `Modifier.shimmer`, `SkeletonCrossfade` | See performance notes. |
| `rememberAnchoredReveal(expanded)`, `Modifier.anchoredReveal(state, fromTop, clipShape)` | Menu / dropdown / popover panel: eased opacity, scale 0.8 to 1 from the anchor edge, clip reveal from the anchor side, early content fade (`state.contentAlpha`). Keep the popup composed while `state.isVisible`. Interruptible; a 100 ms fade when reduced. |
| `animateDisclosureRotation(expanded)` | Chevron 0 to 180 degrees, asymmetric springs; snaps when reduced. |

List items:

```kotlin
LazyColumn { items(rows, key = { it.id }) { Row(Modifier.then(motionItem())) { /* ... */ } } }
```

## Selection motion (tabs and segmented controls)

`SelectionMotion.kt` makes a selection a continuous **position** (`1.4f` = 40 % of the way from
segment 1 to segment 2), so an indicator can follow a pager under the finger instead of jumping.

| API | Notes |
|---|---|
| `PagerState.selectionPosition()` | `currentPage + currentPageOffsetFraction`, clamped. Read it in draw/layout lambdas. |
| `PagerState.animateToPageExactly(page, spec)` | `animateScrollToPage`, then removes a residual offset (a spring across several pages can stop a pixel short). Interrupted animations are left alone. |
| `animateSelectionPosition(selectedIndex)` | `State<Float>` for controls without a pager: Expressive spring (small overshoot), retargets from the current value and velocity; a negative index keeps the position. |
| `SelectionMotion.span(position, count, stretch, start, end)` | Indicator bounds between two segments. With `stretch` the start edge eases in and the end edge eases out, so the leading edge moves first in both directions and the indicator is widest midway; at an integer position it equals the segment exactly. |
| `SelectionMotion.weight(position, index)` | 1 on the segment, linear to 0 one segment away (check marks, emphasis). |
| `SelectionMotion.stretch(reduced)` | `IndicatorStretch` (0.6), 0 under reduced motion (plain translation). |
| `SelectionMotion.settleSpec(reduced)`, `rememberSelectionSettleSpec()` | Gentle spring (380 / 0.9) to settle a released pager (`PagerDefaults.flingBehavior(snapAnimationSpec = ...)`) and for `animateScrollToPage` on a tab tap; reduced: 1400 / 1.0, short and without overshoot. |
| `SelectionMotion.indicatorSpec(reduced)` | Expressive spring (700 / 0.75) for a self-animated indicator; reduced: 1400 / 1.0. |

Pager pattern (one `PagerState`, no second selection state):

```kotlin
val pager = rememberPagerState { tabs.size }                    // saveable
val settle = rememberSelectionSettleSpec()
Tabs(selected = pager.targetPage, position = { pager.selectionPosition() },
     onSelect = { scope.launch { pager.animateScrollToPage(it, animationSpec = settle) } })
HorizontalPager(pager, flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = settle)) { ... }
```

Reference usage: the playground's *Animated tabs* demo (`playground/.../SelectionDemos.kt`) draws
the indicator at `span` in `drawBehind` and fades each tab by `weight` in `graphicsLayer`, so
everything frame-dependent is read in draw or layer blocks. Unit tests: `SelectionMotionTest`.

## Reduced motion

`isReducedMotion()` = `LocalReducedMotion.current ?: rememberReducedMotion()`. The system value is
`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`, re-read on lifecycle resume and through a
`ContentObserver`. Provide `LocalReducedMotion` with `true` or `false` to force it (a user setting,
tests, the playground toggle) or leave it `null` to follow the system. Every helper calls
`isReducedMotion()`, so apps configure nothing. Dialogs, snackbars and sheets keep Material defaults;
the library does not restyle them.

## Performance notes

- Animated values are read in `graphicsLayer {}` or draw blocks, so frames invalidate layers, not recomposition.
- `shimmer` builds the `LinearGradient` shader and `Paint` once per size in `drawWithCache`; each
  frame sets a matrix and fills one rect: no allocation, draw-phase invalidation only.
- `ShimmerHost(active = isLoading)` runs one `InfiniteTransition` for all skeletons and stops it when
  not loading or under reduced motion. Without a host each `shimmer` runs its own clock.
- Hero corner animation allocates one `RoundedCornerShape` per frame during the transition only.
- Presets are cached (`MotionSpec.of`); `rememberMotionSpec` is a `remember` lookup.
- Springs for pixel types take `visibilityThreshold` so they settle at one pixel.

## Experimental API status (Compose 1.12.1)

Checked by compiling with no `@OptIn` and zero warnings.

| API | Status in 1.12.1 | Opt-in used |
|---|---|---|
| `SharedTransitionLayout`, `sharedElement`, `sharedBounds`, `ResizeMode`, `OverlayClip`, `BoundsTransform` | stable | none |
| `AnimatedContent`, `AnimatedVisibility`, `Crossfade`, `updateTransition`/`Transition.animateDp` | stable | none |
| `Modifier.animateItem` (lazy list and grid) | stable | none |
| `InfiniteTransition`, `Animatable`, springs, tweens | stable | none |
| `PredictiveBackHandler` (activity-compose 1.13) | stable (compiles without warning) | none |
| `SharedContentConfig(...)` deferred transition overload | `@ExperimentalDeferredTransitionApi` | not used |
| `createComposeRule` (v1) in tests | deprecated, tests use `junit4.v2` | n/a |

The library has no opt-ins. If a future Compose version flips any of these, the opt-in must be
encapsulated in `Hero.kt` / `PredictiveBack.kt` and not leak into the public API.

## Tests

- Unit (`:motion:testDebugUnitTest`): see [testing.md](testing.md) for the full list.
- Instrumented (`:motion:connectedDebugAndroidTest`, needs a device or emulator and
  Espresso 3.7.0 on API 36+): hero completes and leaves no duplicate after back; interrupting a hero
  mid-flight and rapid navigation; missing counterpart; hero modifiers without a shared layout;
  press feedback on down; shimmer off under reduced motion and when not visible, on otherwise.
- Playground smoke test: opens and closes every demo.
- Infinite animations are cancelled by the Compose test policy while the clock auto-advances: pause
  `mainClock.autoAdvance` before `setContent` when testing shimmer.


## SharedImageFlight (tile to viewer)

A progress-driven transform of the viewer itself, with no shared-element overlay, so a predictive
back never swaps surfaces and the preview is proportional to the finger.

- `MotionSharedLayout` provides a `SharedImageRegistry` (`LocalSharedImageRegistry`): bounds by key in
  root coordinates plus `inFlight` (the key whose tile draws nothing).
- `Modifier.sharedImageAnchor(key)` on the tile picture: publishes `boundsInRoot` on every placement,
  removes it on dispose only if it is still the instance that published it (a new instance of the
  same tile, at the same bounds, can publish before the old one is disposed), alpha 0 (read in the layer) while `registry.inFlight == key`. No-op without
  a registry.
- `SharedImageFlightMath.frame(fitted, target, progress, targetCornerPx, viewportOrigin)` is pure:
  `R(p) = lerp(F, T, p)`, scale `lerp(1, max(Tw/Fw, Th/Fh), p)`, picture centred on `R(p)`, clip `R(p)`
  in local (untransformed) coordinates with corner `lerp(0, r, p)`. At `p = 0` it is the identity
  (the modifier disables the clip there, so letterbox and zoomed content are untouched). Without a
  target: scale `lerp(1, 0.85, p)` around the centre and alpha `1 - p`.
- `Modifier.sharedImageFlight(fitted, target, progress, targetCornerRadius, crossfade)` goes on the
  full-viewport viewer: one `graphicsLayer` (origin 0,0; scale, translation, rounded clip, alpha)
  whose lambdas are read in the layer block (no recomposition per frame). `crossfade = true`
  (reduced motion) only fades the viewer.
- `rememberViewerTransitionProgress(scope, gestureProgress)` returns `ViewerTransitionProgress`
  (`0` open, `1` at the tile). `gestureProgress` is the held back gesture's progress or `null` (a
  caller can pass the navigation event dispatcher's `InProgress.latestEvent.progress`;
  `Transition.isSeeking` is a restricted API and fails lint). The library takes no
  `navigationevent` dependency. `.value` is:
  - **held gesture:** the gesture progress itself (direct tracking, no lag). A jump larger than
    0.15 in one event animates with the responsive spring instead of snapping (the platform drops
    the progress to `0` as soon as the finger moves back toward the edge);
  - **held gesture without progress** (some system gesture handlers report start, cancel and
    commit but keep the progress at `0`): after `GestureProgressTimeout` (100 ms) with only zero progress, a peek animates
    to `GesturePeekProgress` (0.33) in `GesturePeek` (140 ms, `EmphasizedDecelerate`). It does not
    follow the finger; it previews the way back. If real progress arrives later, it takes over
    from the value on screen (`ViewerProgressMath.handoff`), so there is no jump. A gesture that
    ends before the timeout plays no peek. Detection is by behaviour only, never by manufacturer
    or OS version;
  - **cancelled** (gesture ended, entry transition heading back to `Visible`): the responsive spring
    (1400, damping 0.9; reduced motion: critically damped) from the value and velocity on screen to
    `0`. Navigation 3 snaps the seeked transition back in one frame, so the flight does not follow
    the transition here;
  - **committed:** `ViewerProgressMath.afterRelease(linear, releasedLinear, releasedVisual)`: an
    `Emphasized` continuation from the value on screen at release to `1`, timed by the entry
    transition's linear progress so it lands exactly when navigation ends (no second animation,
    one navigation);
  - **programmatic open or close:** `Emphasized` over `ViewerFlight` (300 ms).
  The gesture is latched until the transition settles, so a release never changes curve halfway.
- Navigation (caller side): the viewer destination typically uses `ContentTransform(None, <hold>)`;
  on pop the source is drawn below (`targetContentZIndex = -1`) and the viewer draws its own scrim
  with alpha `1 - progress`.
