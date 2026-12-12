# Presets and tokens

All values live in `MotionTokens`; presets (`MotionPreset`) name an intent and resolve to a
`MotionSpec` with a *spatial* spec (movement, size, shape) and an *effects* spec (alpha, colour).
Values follow the Material 3 motion guidance. Unit tests pin every number below
(`MotionSpecTest`, `HeroAndStaggerTest`, `ReducedMotionSubstitutionTest`).

## Presets

| Preset | Spatial | Effects | Reduced spatial | Reduced effects |
|---|---|---|---|---|
| `Expressive` | spring 700 / 0.75 | tween 300 ms | spring 1400 / 1.0 | tween 150 ms |
| `Smooth` (default) | spring 1400 / 0.9 | tween 150 ms | spring 1400 / 1.0 | tween 100 ms |
| `Gentle` | spring 380 / 0.9 | tween 300 ms | spring 1400 / 1.0 | tween 150 ms |
| `Snappy` | spring 1600 / 1.0 | tween 150 ms | spring 1600 / 1.0 | tween 100 ms |
| `Emphasized` | tween 450 ms, emphasized | tween 300 ms | tween 200 ms, emphasized | tween 150 ms |
| `Standard` | tween 300 ms, standard | tween 150 ms | tween 150 ms, standard | tween 100 ms |
| `Subtle` | tween 150 ms, standard | tween 150 ms | tween 100 ms, standard | tween 100 ms |

Springs are written stiffness / damping ratio. Effects always use the standard easing and never
overshoot; only `Expressive` overshoots spatially.

```kotlin
val spec = rememberMotionSpec(MotionPreset.Expressive)   // composable, follows isReducedMotion()
val same = MotionSpec.of(MotionPreset.Expressive, reducedMotion = false)  // pure, cached
spec.spatial<Dp>()                                       // FiniteAnimationSpec<Dp>
spec.spatial(IntOffset.VisibilityThreshold)              // settles at one pixel
spec.effects<Float>()
```

## Tokens

| Token | Default | Reduced |
|---|---|---|
| `Duration.Instant / Short / Medium / Long / Extended` | 50 / 150 / 300 / 450 / 600 ms | 0 / 100 / 150 / 200 / 200 ms |
| `Transition.SearchHeroOpen / SearchHeroClose` | 350 / 300 ms | 150 ms crossfade |
| `Transition.WallpaperHero` (image hero; historical name kept for binary compatibility) | 400 ms | 150 ms crossfade |
| `Transition.ViewerFlight` | 300 ms | 150 ms crossfade |
| `Transition.GestureProgressTimeout / GesturePeek / GesturePeekProgress` | 100 ms / 140 ms / 0.33 | peek uses 150 ms |
| `Transition.ContentStagger` | 160 ms | 0 |
| `Transition.ShimmerCycle` | 1400 ms | no shimmer |
| `Transition.HeroPhaseOne / HeroPhaseTwo` | 150 / 200 ms | n/a |
| `Spring` stiffness responsive / gentle / expressive / snappy | 1400 / 380 / 700 / 1600 | at least 1400 |
| `Spring` damping responsive / gentle / expressive / snappy | 0.9 / 0.9 / 0.75 / 1.0 | 1.0 |
| `Scale.Pressed / Pop / PredictiveBack` | 0.96 / 1.2 / 0.9 | press and pop skipped; predictive back kept |
| `PredictiveBackCornerDp` | 28 | kept |

Easings (`MotionTokens.Easing`): `Standard` (0.4, 0, 0.2, 1), `StandardDecelerate` (0, 0, 0, 1),
`StandardAccelerate` (0.3, 0, 1, 1), `Emphasized` (0.2, 0, 0, 1), `EmphasizedDecelerate`
(0.05, 0.7, 0.1, 1), `EmphasizedAccelerate` (0.3, 0, 0.8, 0.15).

## Hero presets (`MotionTransitions`)

| Preset | Open / close | Spring | Resize | Use with |
|---|---|---|---|---|
| `searchHero()` | 350 / 300 ms | gentle 380 / 0.9 | remeasure | `heroBounds` (search bar to search screen) |
| `wallpaperHero()` | 400 / 400 ms | gentle 380 / 0.9 | scale to bounds, crop | `heroElement` (image to fullscreen; default of `heroElement`) |
| `collectionHero()` | 400 / 400 ms | 700 / 0.9 | scale to bounds, crop | `heroBounds` (card to detail header) |
| `containerHero()` | 300 / 300 ms | 700 / 0.9 | remeasure | `heroBounds` (compact control to expanded surface; default of `heroBounds`) |

`wallpaperHero()` and `collectionHero()` keep their original names for binary compatibility with
existing consumers; they are generic image and card heroes. Build your own with
`HeroSpec(openMillis, closeMillis, stiffness, damping, resizeMode, zIndexInOverlay)`.
