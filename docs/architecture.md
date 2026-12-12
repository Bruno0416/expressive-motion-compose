# Architecture

## Goals and non-goals

- Expressive, interruptible, reduced-motion-aware motion for Jetpack Compose, built **only** on
  Compose's own animation primitives. No parallel animation engine.
- Material-free, Navigation-free, icon-set-free: the library depends on Compose animation,
  foundation and ui, activity-compose (`PredictiveBackHandler`) and lifecycle-runtime-compose
  (reduced-motion refresh on resume). Navigation transitions are plain `ContentTransform`s.
- Independent of any consuming application: no app models, ids, repositories, ViewModels, network
  or storage. `scripts/check_independence.sh` guards this in CI.
- Non-goals: a design system, theming, screen-level components, a navigation framework.

## Modules

```mermaid
flowchart LR
    playground[":playground<br/>demo app"] --> motion[":motion<br/>library/"]
    benchmarks[":benchmarks<br/>com.android.test"] -. instruments .-> playground
    consumer["consuming app<br/>(includeBuild)"] --> motion
```

| Module | Plugin | Purpose |
|---|---|---|
| `:motion` (`library/`) | `com.android.library` | The library. Coordinates `io.github.bruno0416:motion`. |
| `:playground` | `com.android.application` | Standalone demos of every helper; `benchmark` build type for macrobenchmarks. |
| `:benchmarks` | `com.android.test` | Frame timing macrobenchmarks targeting `:playground`. |

## Library layers

The library is small and flat (one package), but its files follow a strict direction:

```mermaid
flowchart TB
    tokens["MotionTokens<br/>raw values"] --> spec["MotionSpec / MotionPreset / MotionScheme<br/>resolved specs"]
    reduced["ReducedMotion<br/>isReducedMotion()"] --> spec
    spec --> helpers["Helpers<br/>Feedback, Components, Lists, Shimmer,<br/>Hero, NavigationTransitions, PredictiveBack,<br/>SelectionMotion, SharedImageFlight"]
    math["Pure maths<br/>SelectionMotion, SharedImageFlightMath, ViewerProgressMath,<br/>MotionStagger, HeroSpec.resolve, internal PredictiveBackMath,<br/>ShimmerMath, GestureProgressFallback"] --> helpers
```

- **Tokens** (`MotionTokens`): every duration, easing, spring and scale. Call sites never hard-code
  numbers.
- **Specs** (`MotionSpec`): a preset resolved for one reduced-motion decision; cached and immutable.
- **Reduced motion** (`ReducedMotion.kt`): `LocalReducedMotion` override, else the system animator
  duration scale.
- **Pure maths**: everything that can be computed without Compose runtime is a pure function or
  object and is unit-tested on the JVM. Internal helpers (`PredictiveBackMath`, `ShimmerMath`,
  `GestureProgressFallback`) are not part of the public API.
- **Helpers**: composables and modifiers that read animated values in layer/draw blocks.

## Rules every helper follows

1. Interruptible and reversible: state targets, `Animatable`, transitions; never blocking `delay`
   chains that cannot be retargeted.
2. Touch feedback starts on the down event; input is observed, never consumed.
3. Only the `Expressive` spring overshoots; effects never do.
4. Reduced motion is honoured through `isReducedMotion()`; no helper needs configuration.
5. Frame-dependent values are read in `graphicsLayer {}` or draw blocks, not in composition.
6. Fallbacks are behaviour-based. The predictive back fallback for platforms that report no gesture
   progress is decided by what the gesture does (no positive progress within
   `GestureProgressTimeout`), never by manufacturer, model or OS version.

## Public API policy

- `explicitApi()` is on; every public symbol has KDoc.
- The public ABI is committed in `library/api/motion.api` and checked by `:motion:apiCheck` (see
  [testing.md](testing.md#public-abi-check)). A change to that file is an API change and needs a
  CHANGELOG entry and the right SemVer bump ([release.md](release.md)).
- No experimental Compose API (`@OptIn`) leaks into the public API; see the table in
  [api.md](api.md#experimental-api-status-compose-1121).

## Build

- Gradle 9.6.1, AGP 9.4.1 with built-in Kotlin, Kotlin 2.4.21, JDK 21. Versions are identical to the
  consuming app because the app includes this build (`includeBuild`) and Gradle rejects two versions
  of one plugin in a composite.
- Single version catalog: `gradle/libs.versions.toml`.
- Dependency locking for every variant's compile and runtime classpath (`gradle.lockfile` per
  module).
