# Licences

## This project's own code

Copyright 2026 Bruno0416. Licensed under the [Apache License, Version 2.0](../LICENSE)
(SPDX: `Apache-2.0`); attribution notices are in [NOTICE](../NOTICE).

Every hand-written Kotlin source, Gradle build script and repository script carries the header
`SPDX-License-Identifier: Apache-2.0`. The remaining files of the owner (documentation, manifests,
lockfiles, the ABI dump, workflows) are covered by the same licence; third-party material is listed
below.

## Provenance

- The library, playground, benchmarks, tests and scripts are original work of the owner. No source
  code is copied or adapted from AndroidX, Material Components, Compose samples or any other
  project.
- Motion values (easing control points such as `CubicBezierEasing(0.2f, 0f, 0f, 1f)`, durations,
  spring stiffness and damping ratios) follow the publicly documented Material 3 motion guidance.
  They are numeric design parameters, not copied source code.
- There is no shape morphing implementation: the library does not use `androidx.graphics.shapes`;
  corner radius animation uses Compose's `RoundedCornerShape`.
- The playground and benchmarks contain no images, fonts, icons or other third-party resources.

## Third-party material

| Material | Where | Licence | Notes |
|---|---|---|---|
| Gradle Wrapper (`gradle-wrapper.jar`, `gradlew`) | `gradle/wrapper/`, `gradlew` | Apache License 2.0 | Redistributed in the repository, unmodified (the JAR matches the official SHA-256 published for Gradle 9.6.1); it downloads Gradle 9.6.1. Its notice is kept in `gradlew` and repeated in [NOTICE](../NOTICE). |
| AndroidX (Compose, Activity, Lifecycle, Test, Benchmark), Material 3 | Gradle dependencies | Apache License 2.0 | Not redistributed: resolved from Google Maven at build time; the AAR does not bundle them. |
| Kotlin standard library, kotlinx-coroutines, JetBrains annotations, JSpecify, Guava `listenablefuture` | transitive runtime dependencies | Apache License 2.0 | Not redistributed. |
| JUnit 4 | test dependency | Eclipse Public License 1.0 | Not redistributed. |
| Hamcrest | transitive test dependency | BSD 3-Clause | Not redistributed. |
| kotlinx-coroutines-test, kotlin-metadata-jvm, binary-compatibility-validator, Error Prone annotations, JSR-305, `javax.inject`, Moshi, Okio, Wire | test, benchmark and build dependencies | Apache License 2.0 | Not redistributed. |

These licences are compatible with distributing this project under Apache-2.0.
