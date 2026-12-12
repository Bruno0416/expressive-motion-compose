# expressive-motion-compose

Expressive, interruptible, reduced-motion-aware motion for Jetpack Compose on Android: tokens and
presets, shared-element heroes and container transforms, navigation transitions, predictive back
previews, selection indicators, press feedback, shimmer and list item motion.

It is a thin layer over Compose's own animation primitives (`SharedTransitionLayout`,
`AnimatedContent`, `AnimatedVisibility`, `Animatable`, springs and tweens): there is no parallel
animation engine, no Material dependency and no Navigation dependency.

| | |
|---|---|
| Coordinates | `io.github.bruno0416:motion:0.1.0` (not published to any Maven repository yet) |
| Package | `io.github.bruno0416.motion` (`explicitApi()`, every public symbol documented) |
| Status | `0.x`: the API may still change between minor versions; changes are tracked in [`library/api/motion.api`](library/api/motion.api) |
| Licence | Not chosen yet: all rights reserved, see [LICENSES/README.md](LICENSES/README.md) |

## Contents

- [Install](#install)
- [Usage](#usage)
- [Presets](#presets)
- [Configuration](#configuration)
- [Reduced motion](#reduced-motion)
- [Compatibility](#compatibility)
- [Testing](#testing)
- [Performance](#performance)
- [Troubleshooting](#troubleshooting)
- [Repository layout](#repository-layout)

## Install

There is no Maven artifact yet. Consume the library from source with a Gradle composite build.

### Composite build (local checkout)

```kotlin
// settings.gradle.kts of the consuming project
includeBuild("../expressive-motion-compose")
```

```kotlin
// build.gradle.kts of the consuming module
dependencies {
    implementation("io.github.bruno0416:motion:0.1.0")
}
```

Gradle substitutes the dependency with the `:motion` project of the included build automatically
(group `io.github.bruno0416` + project name `motion`); the version string is ignored by the
substitution. No `dependencySubstitution` block is needed.

The included build uses its own `gradle/libs.versions.toml`. Keep AGP and the Kotlin plugins at the
same versions in both builds (see [Compatibility](#compatibility)); Gradle fails early when a plugin
is requested with two different versions.

### Git submodule pinned to a commit

```sh
git submodule add <repository-url> third_party/expressive-motion-compose
git -C third_party/expressive-motion-compose checkout <commit-sha>
git add .gitmodules third_party/expressive-motion-compose
```

```kotlin
// settings.gradle.kts
includeBuild("third_party/expressive-motion-compose")
```

Update by checking out another commit in the submodule and committing the new pointer. The
included build also contains the playground and benchmark modules; they are configured but not
built unless a task asks for them.

## Usage

Every snippet below uses the real public API ([full guide](docs/api.md)).

### Hero (shared element)

```kotlin
MotionSharedLayout {                                    // once, above the screen switch
    AnimatedContent(selected) { id ->                   // or a NavDisplay / AnimatedVisibility
        ProvideHeroVisibility(this) {                   // hands the visibility scope to the modifiers
            if (id == null) {
                Grid { index ->
                    Image(
                        painter, null,
                        Modifier.heroElement("img-$index", cornerRadius = 12.dp, counterpartCornerRadius = 0.dp)
                            .clickable { selected = index },
                        contentScale = ContentScale.Crop,
                    )
                }
            } else {
                Image(
                    painter, null,
                    Modifier.fillMaxSize().heroElement("img-$id", cornerRadius = 0.dp, counterpartCornerRadius = 12.dp),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}
```

Without a `MotionSharedLayout`, without a visibility scope or without a counterpart the modifier
renders the element normally (only its static corner clip).

### Container transform / shared bounds

```kotlin
// Compact side
Modifier.heroBounds("panel", MotionTransitions.containerHero(), cornerRadius = 16.dp, counterpartCornerRadius = 28.dp)
    .background(MaterialTheme.colorScheme.primaryContainer)

// Expanded side: same key, corners swapped. Put heroBounds before background/clip/border.
Modifier.heroBounds("panel", MotionTransitions.containerHero(), cornerRadius = 28.dp, counterpartCornerRadius = 16.dp)
```

`MotionTransitions.searchHero()` is tuned for a search bar growing into a search screen;
`collectionHero()` for a card growing into a detail header.

### Navigation transitions

```kotlin
val reduced = isReducedMotion()
AnimatedContent(
    targetState = page,
    transitionSpec = { MotionNavigation.sharedAxis(SharedAxis.X, forward = targetState > initialState, reducedMotion = reduced) },
) { p -> Screen(p) }
```

`MotionNavigation.fadeThrough`, `sharedAxisX/Y/Z` and `predictivePop` return plain
`ContentTransform`s, so they also fit Navigation 3's `NavDisplay(transitionSpec = ..., popTransitionSpec = ..., predictivePopTransitionSpec = ...)`.

### Predictive back

```kotlin
if (overlayOpen) {
    PredictiveBackScale(onBack = { overlayOpen = false }) {
        Overlay()   // scales to 0.9 with 28 dp corners while the gesture progresses
    }
}
```

Cancelling the gesture springs the surface back (Snappy, no overshoot); committing calls `onBack`.
For your own gesture source use `Modifier.predictiveBackScale(progress = { p })`.

### Selection (tabs and segmented controls)

```kotlin
val pager = rememberPagerState { tabs.size }
val settle = rememberSelectionSettleSpec()
val stretch = SelectionMotion.stretch(isReducedMotion())
Row(Modifier.drawBehind {
    val w = size.width / tabs.size
    val span = SelectionMotion.span(pager.selectionPosition(), tabs.size, stretch, { it * w }, { (it + 1) * w })
    drawRoundRect(indicatorColor, Offset(span.start, 0f), Size(span.width, size.height), CornerRadius(size.height / 2))
}) { /* tabs: onClick = { scope.launch { pager.animateToPageExactly(i, settle) } } */ }
HorizontalPager(pager, flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = settle)) { /* pages */ }
```

Without a pager: `val position = animateSelectionPosition(selectedIndex)` and read `position.value`
in a draw block.

### Everyday helpers

```kotlin
Modifier.pressFeedback()                                  // scale 0.96 on touch down, Press role spring back
Modifier.pressFeedback(interactionSource)                 // for items of scrolling grids
Modifier.popOnChange(isFavourite)                         // short pop when the key changes
AnimatedSelection(selected, { FilledIcon() }, { OutlinedIcon() })
ExpandCollapse(visible = expanded) { Details() }
Modifier.staggerReveal(index, count)                      // last item starts after 160 ms
ShimmerHost(active = loading) {
    SkeletonCrossfade(isLoading = loading, skeleton = {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(base).shimmer(highlight))
    }) { Content() }
}
val shape = animateShape(if (selected) 12.dp else 20.dp)
val progress by animateProgress(downloaded / total.toFloat())
LazyColumn { items(rows, key = { it.id }) { Row(Modifier.then(motionItem())) { /* ... */ } } }
```

## Presets

| Preset | Spatial (movement, size, shape) | Effects (alpha, colour) | Use for |
|---|---|---|---|
| `Expressive` | spring 700 / 0.75 | tween 300 ms | playful feedback with a small overshoot |
| `Smooth` (default) | spring 1400 / 0.9 | tween 150 ms | most UI |
| `Gentle` | spring 380 / 0.9 | tween 300 ms | large, calm movement |
| `Snappy` | spring 1600 / 1.0 | tween 150 ms | immediate, no overshoot |
| `Emphasized` | tween 450 ms, emphasized easing | tween 300 ms | entrances of large surfaces |
| `Standard` | tween 300 ms, standard easing | tween 150 ms | duration-based default |
| `Subtle` | tween 150 ms | tween 150 ms | small, quiet changes |

```kotlin
val spec = rememberMotionSpec(MotionPreset.Gentle)       // already adapted to reduced motion
val offset by animateDpAsState(target, spec.spatial())
val alpha by animateFloatAsState(target, spec.effects())
```

Change the default preset of a subtree with
`CompositionLocalProvider(LocalMotion provides MotionScheme(MotionPreset.Snappy)) { ... }`.
Details, reduced variants and every token: [docs/presets.md](docs/presets.md).

Semantic roles name *why* a value moves and resolve to the same spatial/effects split:
`rememberMotionRole(MotionRole.Press)` (also `Selection`, `Enter`, `Exit`, `Spatial`, `Emphasized`,
`Playful`, `Gesture`). Their effects specs never overshoot; only spatial springs do, moderately.
Table and guarantees: [docs/api.md](docs/api.md#motion-roles).

## Configuration

What the API exposes, knob by knob. Where a knob does not exist it is said so; the library does not
fake one.

| Knob | How | Not available |
|---|---|---|
| Duration | Choose a `MotionPreset` (tween presets use `MotionTokens.Duration`); `HeroSpec(openMillis, closeMillis, ...)`; `staggerReveal(budgetMillis = ...)`. Raw values in `MotionTokens`. | No free duration parameter on `pressFeedback`, `popOnChange`, `ExpandCollapse`, `AnimatedSelection`, `SkeletonCrossfade`, `MotionNavigation` (they use presets or tokens). |
| Easing | Tween presets use `MotionTokens.Easing.Standard` / `Emphasized`; all six Material curves are public in `MotionTokens.Easing` for your own specs. | No easing parameter on the helpers. |
| Spring stiffness / damping | Choose a preset (`preset =` on `pressFeedback`, `AnimatedSelection`, `ExpandCollapse`, `SkeletonCrossfade`, `animateShape`, `animateEffect`, `animateProgress`); `HeroSpec(stiffness, damping)` for heroes. Read values with `MotionSpec.spatialStiffness` / `spatialDamping`. | No free stiffness/damping on the helpers other than through presets and `HeroSpec`. |
| Alpha | `animateEffect(target)` for any float effect; heroes, navigation and selection fades are built in. | No alpha parameter on hero or navigation helpers. |
| Scale | `pressFeedback(pressedScale = ...)`, `popOnChange(peakScale = ...)`, `predictiveBackScale(minScale = ...)`. | Navigation scale constants (`MotionNavigation.FadeThroughScale`, `ZAxisScale`) are fixed. |
| Bounds | `heroBounds(resizeMode = ...)`, `HeroSpec.resizeMode`, `HeroSpec.zIndexInOverlay`; `SharedImageFlightMath.frame(fitted, target, ...)` for viewer flights. | No custom bounds path (bounds follow Compose's `BoundsTransform` spring). |
| Shape | `animateShape(targetRadius)`; hero `cornerRadius` / `counterpartCornerRadius`; `predictiveBackScale(maxCornerRadius = ...)`; `sharedImageFlight(targetCornerRadius = ...)`. | Only rounded-corner shapes are animated. |
| Clipping | Hero corners and the predictive back preview clip automatically to their animated shape. | No switch to disable that clip. |
| Direction | `MotionNavigation.sharedAxis(axis, forward)` and the `sharedAxisX/Y/Z(forward)` shortcuts. | n/a |
| Interruption / reversal | Built in: every helper is state-driven (`Animatable`, transitions) and retargets from the current value and velocity. | No knob, by design. |
| Predictive gesture progress | `Modifier.predictiveBackScale(progress = { ... })`, `PredictiveBackScale(onBack, enabled)`, `rememberViewerTransitionProgress(scope, gestureProgress = { ... })`. | `PredictiveBackScale` reports the commit (`onBack`) only, not a cancel. |
| Reduced motion | `LocalReducedMotion provides true/false/null`. | n/a |
| Shimmer | `shimmer(highlight, visible, bandFraction)`, `ShimmerHost(active)`. | Cycle length is the token `Transition.ShimmerCycle` (1400 ms). |

## Reduced motion

`isReducedMotion()` = `LocalReducedMotion.current ?: rememberReducedMotion()`. The system signal is
`Settings.Global.ANIMATOR_DURATION_SCALE == 0`, re-read on resume and when the setting changes.
Every helper calls it, so nothing needs configuring. Under reduced motion springs become critically
damped and at least 1400 stiff, tweens use `MotionTokens.ReducedDuration`, heroes and navigation
become 150 ms crossfades, stagger and shimmer are off, pops are skipped and the selection indicator
no longer stretches. The predictive back preview is kept: it follows the finger.

## Compatibility

| Component | Version |
|---|---|
| Library `minSdk` / `compileSdk` | 23 / 37 |
| Android Gradle Plugin | 9.4.1 (built-in Kotlin) |
| Kotlin (Compose compiler plugin) | 2.4.21 |
| Compose UI / animation / foundation | 1.12.1 |
| activity-compose / lifecycle | 1.13.0 / 2.11.0 |
| Gradle | 9.6.1 (wrapper) |
| JDK | 21 |

Predictive back progress needs Android 14+ with gesture navigation; earlier versions only deliver
the commit. Playground and benchmarks need API 29+.

## Testing

```sh
./gradlew :motion:testDebugUnitTest            # JVM unit tests (pure maths, presets, reduced motion)
./gradlew :motion:connectedDebugAndroidTest    # instrumented, needs a device or emulator
./gradlew :playground:connectedDebugAndroidTest
scripts/preflight.sh                           # every CI check, locally
```

What is covered and how: [docs/testing.md](docs/testing.md).

## Performance

Animated values are read in layer or draw blocks, so frames invalidate layers instead of
recomposing; the shimmer allocates nothing per frame and one clock drives every skeleton under a
`ShimmerHost`. Frame timing has **not been measured yet**; the macrobenchmarks and the command to
run them are in [docs/performance.md](docs/performance.md).

## Troubleshooting

See [docs/troubleshooting.md](docs/troubleshooting.md): heroes that do not animate, animations that
never play (reduced motion on), predictive back that does not preview, composite build version
conflicts.

## Repository layout

| Path | What |
|---|---|
| `library/` | The library, Gradle project `:motion` |
| `library/api/motion.api` | Committed public ABI dump, checked by `:motion:apiCheck` |
| `playground/` | `:playground`, a standalone demo app of every helper |
| `benchmarks/` | `:benchmarks`, Macrobenchmark frame timing of the playground |
| `docs/` | [Architecture](docs/architecture.md), [API](docs/api.md), [presets](docs/presets.md), [testing](docs/testing.md), [performance](docs/performance.md), [troubleshooting](docs/troubleshooting.md), [CI/CD](docs/ci-cd.md), [release](docs/release.md), [re-enabling CI](docs/reenable-ci.md) |
| `scripts/` | `preflight.sh` and the checks it runs |

Contributing: [CONTRIBUTING.md](CONTRIBUTING.md). Security: [SECURITY.md](SECURITY.md). Changes:
[CHANGELOG.md](CHANGELOG.md).
