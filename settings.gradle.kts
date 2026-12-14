// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "expressive-motion-compose"

// The library. The Gradle path and project name are `motion` so that, with group
// `io.github.bruno0416`, a consumer's `includeBuild()` substitutes `io.github.bruno0416:motion`.
include(":motion")
project(":motion").projectDir = file("library")

// Development-only demo app (never published).
include(":playground")

// Macrobenchmarks of the playground (run on a device only).
include(":benchmarks")
