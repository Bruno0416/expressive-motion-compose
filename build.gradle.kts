// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

// kotlin-metadata-jvm (same version as the Kotlin compiler, so it reads the current metadata) is
// what the binary-compatibility-validator library needs to tell Kotlin visibility apart.
buildscript {
    dependencies { classpath(libs.kotlin.metadata.jvm) }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Not applied: it does not see AGP's built-in Kotlin. It is on the build classpath so
    // :motion:apiBuild can use its library API (kotlinx.validation.api); see library/build.gradle.kts.
    alias(libs.plugins.binary.compatibility.validator) apply false
}

// Dependency locking: the compile and runtime classpaths of every variant (main, unit test,
// instrumented test) are locked in each project's gradle.lockfile. Other AGP-internal resolvable
// configurations are not resolvable on their own (they need variant attributes) and are not locked.
//   ./gradlew resolveAllDependencies --write-locks   refreshes the lockfiles
//   ./gradlew resolveAllDependencies                 verifies them (fails if a resolution differs)
fun Configuration.isLockedClasspath(): Boolean =
    isCanBeResolved && (name.endsWith("CompileClasspath") || name.endsWith("RuntimeClasspath"))

allprojects {
    configurations.matching { it.isLockedClasspath() }.configureEach {
        resolutionStrategy.activateDependencyLocking()
    }

    tasks.register("resolveAllDependencies") {
        group = "verification"
        description = "Resolves every locked classpath (verifies, or with --write-locks writes, gradle.lockfile)."
        notCompatibleWithConfigurationCache("Resolves configurations at execution time")
        doLast {
            // Resolves the dependency graph only (artifacts stay lazy, so no variant-specific artifact
            // attributes are needed) and rethrows failures, including lock violations.
            configurations.filter { it.isLockedClasspath() }.forEach { it.resolvedConfiguration.rethrowFailure() }
        }
    }
}
