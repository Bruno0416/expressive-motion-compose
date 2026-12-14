# expressive-motion-compose

Expressive, interruptible, reduced-motion-aware motion for Jetpack Compose on Android: Material 3
motion tokens and presets, shared-element heroes and container transforms, navigation transitions,
predictive back previews, selection indicators, press feedback, shimmer and list item motion.

It is a thin layer over Compose's own animation primitives (`SharedTransitionLayout`,
`AnimatedContent`, `AnimatedVisibility`, `Animatable`, springs and tweens): there is no parallel
animation engine, no Material dependency and no Navigation dependency.

| | |
|---|---|
| Coordinates | `io.github.bruno0416:motion:0.1.0`, consumed from source through a Gradle composite build (not published to Maven Central, JitPack or any other repository) |
| Package | `io.github.bruno0416.motion` (`explicitApi()`, every public symbol documented) |
| Status | `0.x`: the API is not stable yet and may change between minor versions; every change is visible in [`library/api/motion.api`](library/api/motion.api) |
| Licence | [Apache License 2.0](LICENSE) |

## Contents

- [Why](#why)
- [Requirements and compatibility](#requirements-and-compatibility)
- [Integration](#integration)
- [Usage](#usage)
- [Presets and tokens](#presets-and-tokens)
- [Customization](#customization)
- [Reduced motion and accessibility](#reduced-motion-and-accessibility)
- [Versioning](#versioning)
- [Building and contributing](#building-and-contributing)
- [Repository layout](#repository-layout)
- [License](#license)

## Why

Compose ships the animation primitives but leaves the motion system to each app: which spring, which
duration, which easing, how a hero clips its corners, what happens under reduced motion. This
library packages one consistent answer based on the Material 3 motion guidance, so every helper
shares the same tokens, retargets from its current value when interrupted and degrades the same way
when the user turns animations off.

## Requirements and compatibility

Versions the library is built and tested with (from [`gradle/libs.versions.toml`](gradle/libs.versions.toml)):

| Component | Version |
|---|---|
| Library `minSdk` / `compileSdk` | 23 / 37 |
| Compose UI / animation / foundation | 1.12.1 |
| activity-compose / lifecycle-runtime-compose | 1.13.0 / 2.11.0 |
| Android Gradle Plugin | 9.4.1 (built-in Kotlin) |
| Kotlin (Compose compiler plugin) | 2.4.21 |
| Gradle | 9.6.1 (wrapper) |
| JDK to run Gradle | 21 |
| Material 3 (playground only, not a library dependency) | 1.5.0 |

Because the library is consumed as an included build, the consuming build must use the **same AGP
and Kotlin plugin versions**; Gradle fails early when one plugin is requested with two versions.

Predictive back progress needs Android 14+ with gesture navigation; earlier versions only deliver
the commit. The playground and benchmarks need API 29+.

## Integration

The library is not published to any Maven repository. Consume it from source with a
[Gradle composite build](https://docs.gradle.org/current/userguide/composite_builds.html) of a git
checkout pinned to a commit (or to a release tag once one exists).

1. Check out the repository at a fixed revision inside (or next to) your project:

   ```sh
   git clone https://github.com/Bruno0416/expressive-motion-compose.git third_party/expressive-motion-compose
   git -C third_party/expressive-motion-compose checkout --detach <commit-sha>
   ```

   Record the SHA in your project (a setup script, or a git submodule, which pins the same way) so
   every build uses the same revision.

2. Include the build in your `settings.gradle.kts`:

   ```kotlin
   // settings.gradle.kts of the consuming project
   includeBuild("third_party/expressive-motion-compose")
   ```

3. Depend on the coordinate in the consuming module:

   ```kotlin
   // build.gradle.kts of the consuming module
   dependencies {
       implementation("io.github.bruno0416:motion:0.1.0")
   }
   ```

Gradle substitutes that coordinate with the `:motion` project of the included build automatically
(group `io.github.bruno0416` + project name `motion`); no `dependencySubstitution` block is needed
and the version string is not used for resolution. The included build also contains the playground
and benchmark modules; they are configured but not built unless a task asks for them.

To update, check out another commit in the clone and record the new SHA.

## Usage

Every snippet uses the real public API ([full guide](docs/api.md)); the [playground](playground/)
contains a runnable demo of each one.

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

`MotionTransitions.searchHero()` is tuned for a search bar growing into a search screen,
`collectionHero()` for a card growing into a detail header and `wallpaperHero()` for an image
thumbnail growing into a fullscreen view.

### Navigation transitions

```kotlin
val reduced = isReducedMotion()
AnimatedContent(
    targetState = page,
    transitionSpec = { MotionNavigation.sharedAxis(SharedAxis.X, forward = targetState > initialState, reducedMotion = reduced) },
) { p -> Screen(p) }
```

`MotionNavigation.fadeThrough`, `sharedAxisX/Y/Z` and `predictivePop` return plain
`ContentTransform`s, so they also fit Navigation 3's
`NavDisplay(transitionSpec = ..., popTransitionSpec = ..., predictivePopTransitionSpec = ...)`.
They are not composable: read `isReducedMotion()` in the caller and pass it in.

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
val shape = animateShape(if (selected) 12.dp else 20.dp)  // animated RoundedCornerShape
val progress by animateProgress(downloaded / total.toFloat())
LazyColumn { items(rows, key = { it.id }) { Row(Modifier.then(motionItem())) { /* ... */ } } }
```

## Presets and tokens

| Preset | Spatial (movement, size, shape) | Effects (alpha, colour) | Use for |
|---|---|---|---|
| `Expressive` | spring 700 / 0.75 | tween 300 ms | playful feedback with a small overshoot |
| `Smooth` (default) | spring 1400 / 0.9 | tween 150 ms | most UI |
| `Gentle` | spring 380 / 0.9 | tween 300 ms | large, calm movement |
| `Snappy` | spring 1600 / 1.0 | tween 150 ms | immediate, no overshoot |
| `Emphasized` | tween 450 ms, emphasized easing | tween 300 ms | entrances of large surfaces |
| `Standard` | tween 300 ms, standard easing | tween 150 ms | duration-based default |
| `Subtle` | tween 150 ms | tween 150 ms | small, quiet changes |

Springs are written as stiffness / damping ratio. Effects tweens use the standard easing.

```kotlin
val spec = rememberMotionSpec(MotionPreset.Gentle)       // already adapted to reduced motion
val offset by animateDpAsState(target, spec.spatial())
val alpha by animateFloatAsState(target, spec.effects())
```

Outside composition use `MotionSpec.of(MotionPreset.Gentle, reducedMotion)`. The raw values are
public in `MotionTokens`: `Duration`, `ReducedDuration`, `Transition`, `Spring`, `Scale` and the six
Material 3 easing curves in `MotionTokens.Easing` (`Standard`, `StandardDecelerate`,
`StandardAccelerate`, `Emphasized`, `EmphasizedDecelerate`, `EmphasizedAccelerate`). Every token
and its reduced variant: [docs/presets.md](docs/presets.md).

Semantic roles name *why* a value moves and resolve to the same spatial/effects split:
`rememberMotionRole(MotionRole.Press)` (also `Selection`, `Enter`, `Exit`, `Spatial`, `Emphasized`,
`Playful`, `Gesture`). Their effects specs never overshoot; only spatial springs do, moderately.
Table and guarantees: [docs/api.md](docs/api.md#motion-roles).

## Customization

What the API exposes, knob by knob. Where a knob does not exist it is said so.

| Knob | How | Not available |
|---|---|---|
| Default preset of a subtree | `CompositionLocalProvider(LocalMotion provides MotionScheme(MotionPreset.Snappy)) { ... }` | n/a |
| Duration | Choose a `MotionPreset` (tween presets use `MotionTokens.Duration`); `HeroSpec(openMillis, closeMillis, ...)`; `staggerReveal(budgetMillis = ...)`. | No free duration parameter on `pressFeedback`, `popOnChange`, `ExpandCollapse`, `AnimatedSelection`, `SkeletonCrossfade`, `MotionNavigation` (they use presets or tokens). |
| Easing | Tween presets use `MotionTokens.Easing.Standard` / `Emphasized`; all six curves are public for your own specs. | No easing parameter on the helpers. |
| Spring stiffness / damping | Choose a preset (`preset =` on `pressFeedback`, `AnimatedSelection`, `ExpandCollapse`, `SkeletonCrossfade`, `animateShape`, `animateEffect`, `animateProgress`); `HeroSpec(stiffness, damping)` for heroes. Read values with `MotionSpec.spatialStiffness` / `spatialDamping`. | No free stiffness/damping on the helpers other than through presets and `HeroSpec`. |
| Alpha | `animateEffect(target)` for any float effect; heroes, navigation and selection fades are built in. | No alpha parameter on hero or navigation helpers. |
| Scale | `pressFeedback(pressedScale = ...)`, `popOnChange(peakScale = ...)`, `predictiveBackScale(minScale = ...)`. | Navigation scale constants (`MotionNavigation.FadeThroughScale`, `ZAxisScale`) are fixed. |
| Bounds | `heroBounds(resizeMode = ...)`, `HeroSpec.resizeMode`, `HeroSpec.zIndexInOverlay`; `SharedImageFlightMath.frame(...)` for viewer flights. | No custom bounds path (bounds follow Compose's `BoundsTransform` spring). |
| Shape | `animateShape(targetRadius)`; hero `cornerRadius` / `counterpartCornerRadius`; `predictiveBackScale(maxCornerRadius = ...)`; `sharedImageFlight(targetCornerRadius = ...)`. | Only rounded-corner radii are animated; there is no shape morphing between arbitrary shapes. |
| Direction | `MotionNavigation.sharedAxis(axis, forward)` and the `sharedAxisX/Y/Z(forward)` shortcuts. | n/a |
| Interruption / reversal | Built in: every helper is state-driven (`Animatable`, transitions) and retargets from the current value and velocity. | No knob, by design. |
| Predictive gesture progress | `Modifier.predictiveBackScale(progress = { ... })`, `PredictiveBackScale(onBack, enabled)`, `rememberViewerTransitionProgress(scope, gestureProgress = { ... })`. | `PredictiveBackScale` reports the commit (`onBack`) only, not a cancel. |
| Shimmer | `shimmer(highlight, visible, bandFraction)`, `ShimmerHost(active)`. | The cycle length is the token `Transition.ShimmerCycle` (1400 ms). |

## Reduced motion and accessibility

Reduced motion is the accessibility feature the library implements:

- `isReducedMotion()` returns `LocalReducedMotion.current ?: rememberReducedMotion()`. The system
  signal is `Settings.Global.ANIMATOR_DURATION_SCALE == 0` (animations turned off in the developer
  or accessibility settings), re-read when the host lifecycle resumes and when the setting changes.
- Provide `LocalReducedMotion provides true` (or `false`) to force the decision, for example from an
  in-app setting or a test.
- The composable helpers call `isReducedMotion()` themselves; the non-composable builders
  (`MotionNavigation`, `MotionSpec.of`, `SelectionMotion.*Spec`, `MotionDefaults`) take a
  `reducedMotion` parameter.
- Under reduced motion springs become critically damped and at least 1400 stiff, tweens use
  `MotionTokens.ReducedDuration`, heroes and navigation become 150 ms crossfades, stagger and
  shimmer are off, press feedback and pops are skipped and the selection indicator no longer
  stretches. The predictive back preview is kept because it follows the finger.

The library does not change semantics, focus, touch targets or content descriptions; those remain
the responsibility of the composables you apply it to.

## Versioning

The library follows [Semantic Versioning 2.0.0](https://semver.org/). The version lives in
`VERSION_NAME` in [`gradle.properties`](gradle.properties) (currently `0.1.0`). While the version is
`0.x` the public API is not stable: a minor version may contain breaking changes. Every public ABI
change shows up in the committed dump [`library/api/motion.api`](library/api/motion.api), is checked
by `./gradlew :motion:apiCheck` and is listed in [CHANGELOG.md](CHANGELOG.md). Release process:
[docs/release.md](docs/release.md).

## Building and contributing

Requirements: JDK 21 to run Gradle, an Android SDK with platform 37 (`ANDROID_HOME`, or `sdk.dir`
in an untracked `local.properties`), Python 3 with PyYAML for the repository checks.

```sh
./gradlew :motion:assembleRelease               # the library AAR
./gradlew :motion:testDebugUnitTest             # JVM unit tests (pure maths, presets, reduced motion)
./gradlew :motion:lintDebug :motion:apiCheck    # lint and public ABI check
./gradlew resolveAllDependencies                # verifies the dependency lockfiles
./gradlew :playground:installDebug              # installs the demo app on a device
./gradlew :motion:connectedDebugAndroidTest     # instrumented tests, needs a device or emulator
scripts/preflight.sh                            # every CI check, locally
```

What is tested and how: [docs/testing.md](docs/testing.md). Frame timing has **not been measured
yet**; the macrobenchmarks and how to run them are in [docs/performance.md](docs/performance.md).
Common problems: [docs/troubleshooting.md](docs/troubleshooting.md). Contribution workflow:
[CONTRIBUTING.md](CONTRIBUTING.md). Security reports: [SECURITY.md](SECURITY.md).

## Repository layout

| Path | What |
|---|---|
| `library/` | The library, Gradle project `:motion` |
| `library/api/motion.api` | Committed public ABI dump, checked by `:motion:apiCheck` |
| `playground/` | `:playground`, a standalone demo app of every helper (never published) |
| `benchmarks/` | `:benchmarks`, Macrobenchmark frame timing of the playground |
| `docs/` | [Architecture](docs/architecture.md), [API](docs/api.md), [presets](docs/presets.md), [testing](docs/testing.md), [performance](docs/performance.md), [troubleshooting](docs/troubleshooting.md), [CI/CD](docs/ci-cd.md), [release](docs/release.md), [re-enabling CI](docs/reenable-ci.md) |
| `scripts/` | `preflight.sh` and the checks it runs |

## License

Copyright 2026 Bruno0416. Licensed under the [Apache License, Version 2.0](LICENSE); see
[NOTICE](NOTICE). Third-party material and provenance: [LICENSES/README.md](LICENSES/README.md).
