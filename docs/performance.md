# Performance

## Status: not yet measured

No frame timing numbers exist for this library yet. Nothing in this repository should be read as
a measured result until the benchmarks below have been run on a physical device and their output
recorded here with the device, OS version and commit.

## How to measure

The `:benchmarks` module (Macrobenchmark, `com.android.test`) measures `FrameTimingMetric`
(`frameDurationCpuMs`, `frameOverrunMs`) on the playground's non-debuggable `benchmark` build,
5 iterations each:

| Benchmark | Scenario |
|---|---|
| `hero` | grid tile to fullscreen view and back (`heroElement`) |
| `sharedTransition` | compact button to expanded panel and back (`heroBounds`, `containerHero`) |
| `selection` | four tab taps driving the pager and the stretching indicator |
| `predictiveBack` | one cancelled edge swipe (out and back), then one committed swipe |
| `shimmer` | 3 s of the shared shimmer clock over skeletons |
| `multipleAnimations` | three list shuffles: every item animates its placement at once |

Run on a physical device (API 29+, gesture navigation for `predictiveBack`, animations on, screen
unlocked):

```sh
./gradlew :benchmarks:connectedBenchmarkAndroidTest
```

Results: `benchmarks/build/outputs/connected_android_test_additional_output/benchmark/connected/<device>/`
(JSON and Perfetto traces). Emulators produce numbers that are not representative; Macrobenchmark
warns about them.

## Design choices that matter for performance

- Animated values are read in `graphicsLayer {}` or draw blocks (`pressFeedback`, `popOnChange`,
  `staggerReveal`, `predictiveBackScale`, `sharedImageFlight`, selection indicators in the
  playground), so frames invalidate layers or draw, not composition.
- `shimmer` builds its `LinearGradient` and `Paint` once per size in `drawWithCache`; each frame sets
  a translation matrix and fills one rectangle: no allocation, draw-phase invalidation only.
- `ShimmerHost(active = isLoading)` runs one `InfiniteTransition` for every skeleton below it and
  stops it when not loading or under reduced motion.
- The hero corner animation allocates one `RoundedCornerShape` per frame, only while a hero runs.
- Presets are cached (`MotionSpec.of`); `rememberMotionSpec` is a `remember` lookup.
- Springs for pixel types take a `visibilityThreshold` so they settle at one pixel.
