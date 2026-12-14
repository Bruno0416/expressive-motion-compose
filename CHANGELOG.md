# Changelog

All notable changes to `io.github.bruno0416:motion` are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.1.0] - 2026-12-14

First public version, licensed under Apache-2.0. The library was extracted from the application
that originally hosted it; the public API is identical to the code it was extracted from (verified
against the committed `library/api/motion.api`). Consumed from source through a Gradle composite
build; not published to any Maven repository.

### Added

- Motion tokens (`MotionTokens`: durations and their reduced counterparts, named transition
  durations, springs, the six Material 3 easing curves, scales) and seven presets (`MotionPreset`,
  `MotionSpec`, `MotionScheme`, `LocalMotion`, `rememberMotionSpec`).
- Reduced motion: `isReducedMotion()`, `rememberReducedMotion()`, `LocalReducedMotion`, honoured by
  every composable helper.
- Shared-element heroes and container transforms (`MotionSharedLayout`, `heroElement`,
  `heroBounds`, `HeroSpec`, `MotionTransitions`) and the shared image flight for viewers
  (`sharedImageAnchor`, `sharedImageFlight`, `rememberViewerTransitionProgress`).
- Navigation transitions as `ContentTransform`s (`MotionNavigation`: fade through, shared axis X/Y/Z,
  predictive pop).
- Predictive back preview (`PredictiveBackScale`, `Modifier.predictiveBackScale`).
- Selection indicators for tabs and segmented controls (`SelectionMotion`, `selectionPosition`,
  `animateToPageExactly`, `animateSelectionPosition`).
- Everyday helpers: `pressFeedback`, `popOnChange`, `AnimatedSelection`, `ExpandCollapse`,
  `SkeletonCrossfade`, `animateShape`, `animateEffect`, `animateProgress`, `shimmer` /
  `ShimmerHost`, `staggerReveal`, `motionItem`.
- Apache License 2.0 (`LICENSE`, `NOTICE`) and SPDX headers on the sources.
- Standalone Gradle build: `:motion` (library, `library/`), `:playground`, `:benchmarks`.
- Committed public ABI dump and `:motion:apiCheck` / `:motion:apiDump`.
- Dependency locking for every variant classpath.
- Playground demos: container transform, animated tabs (pager and segmented control), predictive
  back completion counter; test tags for the smoke test and benchmarks.
- Macrobenchmarks (frame timing) for hero, shared transition, selection, predictive back, shimmer
  and multiple simultaneous animations. Not run yet: no numbers.
- JVM unit tests for the predictive back preview maths, the delayed/absent gesture progress
  fallback decision, the shimmer sweep and reduced-motion substitution.
- CI and release workflows (suspended behind `CI_ENABLED`), local `scripts/preflight.sh`.

### Changed

- KDoc of the image hero (`MotionTransitions.wallpaperHero()`, `MotionTokens.Transition.WallpaperHero`)
  and of `MotionTokens` no longer refers to the original application; names are unchanged for binary
  compatibility.
- Internal refactor without behaviour change: the predictive back preview, the shimmer offset and the
  gesture progress fallback decision moved into internal pure helpers so they can be unit-tested.

### Removed

- The playground no longer depends on any icon library.
