# Troubleshooting

## Nothing animates, or everything is a quick crossfade

Reduced motion is on. The system signal is the animator duration scale: *Developer options >
Animator duration scale > Animation off* (or `adb shell settings put global animator_duration_scale 0`)
turns it on. Emulators started with animations disabled (common in CI) are in reduced motion too.
Force it per subtree with `CompositionLocalProvider(LocalReducedMotion provides false) { ... }` to
check.

## A hero does not animate

- `MotionSharedLayout` must wrap the `AnimatedContent` / `AnimatedVisibility` / `NavDisplay` that
  swaps the screens, and each screen must call `ProvideHeroVisibility(this) { ... }` with its own
  scope.
- Both sides need the same `key` and must be composed during the transition. A key that exists on
  one side only renders normally (by design).
- Put `heroBounds` before `background`, `clip` and `border`, and do not add your own `clip` with a
  different radius on the hero node: the library animates the corner itself.

## The predictive back preview does not show

- Android 14+ with gesture navigation is needed for gesture progress; on Android 13 enable
  *Predictive back animations* in developer options and set `android:enableOnBackInvokedCallback="true"`
  in the manifest. Older versions only deliver the commit.
- `PredictiveBackScale` must be enabled (`enabled = true`) and be the innermost back handler.
- Some system gesture handlers report start, cancel and commit but no progress. The viewer flight
  (`rememberViewerTransitionProgress`) detects that by behaviour and plays a short peek;
  `PredictiveBackScale` only shows the commit in that case.

## The shimmer never stops / never starts

`ShimmerHost(active = isLoading)` stops the shared clock when `active` is false or under reduced
motion. `shimmer(visible = false)` draws nothing. In Compose UI tests pause `mainClock.autoAdvance`
before `setContent`, or the infinite transition is cancelled by the test policy.

## Composite build: plugin version conflict

`includeBuild` fails with a message about a plugin requested with different versions when the
consuming build and this build use different AGP or Kotlin plugin versions. Align
`gradle/libs.versions.toml` in both (see [README compatibility](../README.md#requirements-and-compatibility)).

## Composite build: the dependency is not substituted

The dependency must be `io.github.bruno0416:motion` (group from `GROUP` in `gradle.properties`,
name from the Gradle project `:motion`). `./gradlew :app:dependencies --configuration debugCompileClasspath`
should show `io.github.bruno0416:motion:0.1.0 -> project ':expressive-motion-compose:motion'`.

## `apiCheck` fails

The public ABI changed. If intended, run `./gradlew :motion:apiDump`, review the diff of
`library/api/motion.api`, add a CHANGELOG entry and commit both. If not intended, the change broke
compatibility: revert it or mark the new declaration `internal`.

## `resolveAllDependencies` fails with "Dependency version enforced by Dependency Locking"

A dependency changed without updating the lockfiles. Run
`./gradlew resolveAllDependencies --write-locks`, review the lockfile diff and commit it.
