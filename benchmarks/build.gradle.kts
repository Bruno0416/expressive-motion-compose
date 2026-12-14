// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

plugins {
    alias(libs.plugins.android.test)
}

// Macrobenchmarks (frame timing) of the playground's `benchmark` build. They only run on a device
// or emulator: `./gradlew :benchmarks:connectedBenchmarkAndroidTest`. CI only assembles them.
android {
    namespace = "io.github.bruno0416.motion.benchmarks"
    compileSdk = 37
    defaultConfig {
        minSdk = 29
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        create("benchmark") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }
    targetProjectPath = ":playground"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
}

// Only the benchmark variant makes sense: it targets the playground's non-debuggable build.
androidComponents {
    beforeVariants(selector().all()) { it.enable = it.buildType == "benchmark" }
}
