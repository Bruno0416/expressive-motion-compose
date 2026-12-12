# Licences

## This project's own code

**No licence has been chosen yet.** Until the owner decides, the repository is private and all
rights are reserved: no permission is granted to use, copy, modify or distribute the code. A
`LICENSE` file will be added at the root when a licence is chosen, and this section updated.

## Third-party material

| Material | Where | Licence | Notes |
|---|---|---|---|
| Gradle Wrapper (`gradle-wrapper.jar`, `gradlew`) | `gradle/wrapper/`, `gradlew` | Apache License 2.0 | Redistributed in the repository, unmodified; it downloads Gradle 9.6.1. |
| AndroidX (Compose, Activity, Lifecycle, Test, Benchmark), Material 3 | Gradle dependencies | Apache License 2.0 | Not redistributed: resolved from Google Maven at build time; the AAR does not bundle them. |
| JUnit 4 | test dependency | Eclipse Public License 1.0 | Not redistributed. |
| kotlinx-coroutines-test, kotlin-metadata-jvm, binary-compatibility-validator | test/build dependencies | Apache License 2.0 | Not redistributed. |

Easing curves and duration values follow the publicly documented Material 3 motion guidance; no
third-party source code is copied into the library.
