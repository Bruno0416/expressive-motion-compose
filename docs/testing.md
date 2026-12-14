# Testing

| Level | Command | Runs where |
|---|---|---|
| JVM unit tests | `./gradlew :motion:testDebugUnitTest` | locally and in CI (`unit-tests`) |
| Instrumented (library) | `./gradlew :motion:connectedDebugAndroidTest` | device or emulator only |
| Instrumented (playground smoke) | `./gradlew :playground:connectedDebugAndroidTest` | device or emulator only |
| Instrumented compile only | `./gradlew :motion:assembleAndroidTest :playground:assembleAndroidTest` | locally and in CI (`benchmarks`) |
| Public ABI | `./gradlew :motion:apiCheck` | locally and in CI (`api-check`) |
| Everything CI runs | `scripts/preflight.sh` (add `--device` for instrumented tests) | locally |

## JVM unit tests (`library/src/test`)

All of them test pure code: no Robolectric, no Compose runtime, deterministic.

| Test | Covers |
|---|---|
| `MotionSpecTest` | token table, spring presets, duration presets, reduced springs (critically damped, at least 1400), reduced durations, effects never overshoot, caching, `MotionScheme`, animator scale to reduced motion |
| `HeroAndStaggerTest` | chained hero phases (150 + 200 ms), image hero 400 ms, reduced hero crossfade, stagger budget and edge cases, fade-through split |
| `MotionRolesTest` | motion roles: effects never overshoot in any role (sampled, critically damped springs), only spatial springs overshoot and only moderately (damping 0.7 to 0.85, peak under 6 %), press 70 to 120 ms, selection 150 to 280 ms, spatial/gesture/enter 200 to 350 ms, exit shorter than enter with emphasized curves, reduced motion snaps spatial specs and shortens effects to 100 ms, caching, role-based item motion |
| `SelectionMotionTest` | selection position and clamping, per-segment weight, indicator span at rest, translation only without stretch, stretch in both directions, monotonic edges, reduced selection springs |
| `SharedImageFlightMathTest` | flight geometry (identity, crop to tile, centring, proportional progress, monotonic clip, clamping, no-target fallback, crossfade); release continuation (`afterRelease`) and peek handoff (`handoff`): cancellation and reversal maths |
| `SharedImageRegistryTest` | anchor ownership when tiles re-enter composition |
| `GestureProgressFallbackTest` | delayed/absent predictive back progress: peek only while held without progress, no peek after real progress or after release, handoff without a jump, reset per gesture, jump detection |
| `PredictiveBackMathTest` | predictive back preview scale and corner: endpoints, proportionality, clamping, monotonicity |
| `ShimmerMathTest` | shimmer band width and sweep offset over a cycle (enters and leaves cleanly, constant speed) |
| `ReducedMotionSubstitutionTest` | reduced motion swaps navigation transitions for the 150 ms crossfade, item motion for critically damped/short specs, never lengthens a preset, removes selection stretch |

Not unit-tested on the JVM, because the logic lives in Compose runtime callbacks: the spring-back of
`PredictiveBackScale` on cancel, `popOnChange` sequencing, `animateSelectionPosition` retargeting.
They are exercised by the instrumented tests and the playground.

## Instrumented tests

- `MotionInstrumentedTest` (`library/src/androidTest`): hero completes and leaves no duplicate after
  back; interrupting a hero mid-flight reverses without crash; missing counterpart leaves no orphan;
  hero modifiers without a shared layout; press feedback on down; shimmer off under reduced motion,
  off when not visible, drawing otherwise.
- `PlaygroundSmokeTest` (`playground/src/androidTest`): opens and closes every demo.

Notes: they need Espresso 3.7.0 on API 36+. Keep the device's animator duration scale at 1: a scale
of 0 *is* the library's reduced-motion signal. Infinite animations are cancelled by the Compose test
policy while the clock auto-advances: pause `mainClock.autoAdvance` before `setContent` when testing
the shimmer.

## Public ABI check

The binary-compatibility-validator Gradle plugin (0.18.1) and Kotlin's built-in `abiValidation`
(Kotlin 2.4.21) were both tried; with AGP 9's built-in Kotlin neither sees the Android target and
both produce an empty dump. Opting out of built-in Kotlin to apply `org.jetbrains.kotlin.android`
is deprecated in AGP 9.4 and failed to compile the library. So `library/build.gradle.kts` registers:

- `:motion:apiBuild`: reads the release classes from AGP's Variant API
  (`ScopedArtifact.CLASSES`, project scope) and dumps them with the validator's own library API
  (`kotlinx.validation.api.loadApiFromJvmClasses` + `filterOutNonPublic` + `dump`, the pinned
  validator 0.18.1 on the build classpath with `kotlin-metadata-jvm` 2.4.21);
- `:motion:apiCheck` (part of `check`): fails when the dump differs from `library/api/motion.api`;
- `:motion:apiDump`: rewrites `library/api/motion.api`.

The dump format is the validator's `.api` format, Kotlin visibility aware (internal declarations
are excluded). When an intended API change fails `apiCheck`, run `apiDump`, review the diff and
commit it with the change. If a future AGP/Kotlin combination lets the plugin see the target again,
switch to it and delete the custom tasks.

## Dependency locks

`./gradlew resolveAllDependencies` resolves every locked classpath against the committed
`gradle.lockfile`s and fails on any difference. After changing a dependency, run
`./gradlew resolveAllDependencies --write-locks` and commit the lockfiles. The build script
classpath (Gradle plugins) is not locked; plugin versions are pinned in the version catalog.
