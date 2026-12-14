// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

import kotlinx.validation.api.dump
import kotlinx.validation.api.filterOutNonPublic
import kotlinx.validation.api.loadApiFromJvmClasses

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

// Coordinates io.github.bruno0416:motion:<VERSION_NAME>. A consumer's includeBuild() substitutes
// this module for that dependency automatically (group + project name).
group = providers.gradleProperty("GROUP").get()
version = providers.gradleProperty("VERSION_NAME").get()

// Standalone, app-independent library: expressive motion for Jetpack Compose.
kotlin { explicitApi() }

android {
    namespace = "io.github.bruno0416.motion"
    compileSdk = 37
    defaultConfig {
        minSdk = 23
        consumerProguardFiles("consumer-rules.pro")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    api(libs.compose.animation)
    api(libs.compose.foundation) // public API exposes PagerState (SelectionMotion.kt)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

// ---------------------------------------------------------------------------------------------
// Public ABI check.
//
// Neither the binary-compatibility-validator Gradle plugin nor Kotlin's built-in `abiValidation`
// sees the Android target when AGP 9 compiles Kotlin itself (built-in Kotlin): both produce an
// empty dump (see docs/testing.md). The dump is therefore produced with the validator's own
// library API (`kotlinx.validation.api`, the pinned binary-compatibility-validator on the build
// classpath) from the release classes that AGP hands out through the Variant API. The format is
// the validator's `.api` format.
//
//   ./gradlew :motion:apiDump    writes library/api/motion.api (commit it with the API change)
//   ./gradlew :motion:apiCheck   fails when the public ABI differs from the committed dump
// ---------------------------------------------------------------------------------------------

abstract class ApiBuildTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val jars: ListProperty<RegularFile>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dirs: ListProperty<Directory>

    @get:OutputFile
    abstract val output: RegularFileProperty

    @TaskAction
    fun build() {
        val classFiles = dirs.get().flatMap { dir ->
            dir.asFile.walk().filter { it.isFile && it.name.endsWith(".class") }.toList()
        }.sortedBy { it.invariantSeparatorsPath }
        check(jars.get().isEmpty()) { "Unexpected class jars in the project scope: ${jars.get()}" }
        check(classFiles.isNotEmpty()) { "No compiled classes found: the ABI dump would be empty" }
        val api = classFiles.asSequence().map { it.inputStream() }
            .loadApiFromJvmClasses()
            .filterOutNonPublic(nonPublicPackages = emptyList(), nonPublicClasses = listOf("io/github/bruno0416/motion/R"))
        output.get().asFile.bufferedWriter().use { api.dump(it) }
    }
}

abstract class ApiCompareTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val generated: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val committed: RegularFileProperty

    @TaskAction
    fun compare() {
        val expected = committed.get().asFile.readText()
        val actual = generated.get().asFile.readText()
        if (expected != actual) {
            throw GradleException(
                "Public ABI differs from ${committed.get().asFile}.\n" +
                    "Review the change; if it is intended run `./gradlew :motion:apiDump` and commit the dump.\n" +
                    "Generated dump: ${generated.get().asFile}",
            )
        }
    }
}

val apiBuild = tasks.register<ApiBuildTask>("apiBuild") {
    group = "verification"
    description = "Builds the public ABI dump of the release classes."
    output.set(layout.buildDirectory.file("api/motion.api"))
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.artifacts.forScope(com.android.build.api.variant.ScopedArtifacts.Scope.PROJECT)
            .use(apiBuild)
            .toGet(com.android.build.api.artifact.ScopedArtifact.CLASSES, ApiBuildTask::jars, ApiBuildTask::dirs)
    }
}

val committedApi = layout.projectDirectory.file("api/motion.api")

tasks.register<Copy>("apiDump") {
    group = "verification"
    description = "Writes the public ABI dump to library/api/motion.api."
    from(apiBuild.flatMap { it.output })
    into(layout.projectDirectory.dir("api"))
}

val apiCheck = tasks.register<ApiCompareTask>("apiCheck") {
    group = "verification"
    description = "Fails when the public ABI differs from library/api/motion.api."
    generated.set(apiBuild.flatMap { it.output })
    committed.set(committedApi)
}

tasks.named("check") { dependsOn(apiCheck) }
