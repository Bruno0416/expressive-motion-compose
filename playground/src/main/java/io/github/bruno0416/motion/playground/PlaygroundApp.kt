// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.github.bruno0416.motion.LocalReducedMotion
import io.github.bruno0416.motion.MotionNavigation
import io.github.bruno0416.motion.SharedAxis
import io.github.bruno0416.motion.isReducedMotion
import io.github.bruno0416.motion.pressFeedback
import io.github.bruno0416.motion.rememberReducedMotion
import io.github.bruno0416.motion.staggerReveal

/**
 * The demos of the playground. The enum [name] is also the test tag of the home entry
 * (`demo-<name>`), used by the smoke test and the macrobenchmarks: keep names stable.
 */
enum class Demo(val title: String, val subtitle: String) {
    Presets("Presets gallery", "Compare presets, tune duration, stiffness, damping, scale, alpha, direction"),
    SearchHero("1  Search transition", "Search bar grows into the search screen (heroBounds, searchHero)"),
    ImageHero("2  Image hero", "Grid tile grows into a fullscreen view (heroElement, shared element)"),
    SharedBounds("3  Shared bounds", "Card grows into a detail header while contents crossfade (heroBounds)"),
    ContainerTransform("4  Container transform", "A compact button morphs into an expanded panel (containerHero)"),
    BottomSheet("5  Bottom sheet", "Material sheet with a staggered content reveal"),
    Chips("6  Animated chips", "Selection changes shape, colour and mark"),
    Favourite("7  Favourite", "Pop and icon swap"),
    Tabs("8  Animated tabs", "Pager-driven indicator that stretches between tabs (SelectionMotion)"),
    Expandable("9  Expandable section", "Expand and collapse with sizing"),
    Shimmer("10  Shimmer", "One shared clock, skeleton to content"),
    AnimatedList("11  Animated list", "Add, remove and shuffle with item placement"),
    Navigation("12  Navigation transitions", "Fade through and shared axis X, Y, Z"),
    PredictiveBack("13  Predictive back", "Scale 0.9 and 28 dp corners; cancel springs back, commit closes"),
    ReducedMotion("14  Reduced motion", "Override the system setting"),
}

/** How the playground decides whether motion is reduced. */
enum class ReducedChoice(val label: String) { System("System"), On("Reduced"), Off("Full motion") }

@Composable
fun PlaygroundApp() {
    var choice by rememberSaveable { mutableStateOf(ReducedChoice.System) }
    var demoName by rememberSaveable { mutableStateOf<String?>(null) }
    val demo = demoName?.let { Demo.valueOf(it) }
    val systemReduced = rememberReducedMotion()
    val override = when (choice) {
        ReducedChoice.System -> null
        ReducedChoice.On -> true
        ReducedChoice.Off -> false
    }
    CompositionLocalProvider(LocalReducedMotion provides override) {
        val reduced = isReducedMotion()
        BackHandler(enabled = demo != null) { demoName = null }
        Surface(
            // Exposes test tags as resource ids so UiAutomator (macrobenchmarks) can find them.
            Modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            color = MaterialTheme.colorScheme.background,
        ) {
            AnimatedContent(
                targetState = demo,
                transitionSpec = { MotionNavigation.sharedAxis(SharedAxis.X, forward = targetState != null, reducedMotion = reduced) },
                label = "playgroundNav",
            ) { target ->
                if (target == null) {
                    Home(
                        choice = choice,
                        onChoice = { choice = it },
                        systemReduced = systemReduced,
                        onOpen = { demoName = it.name },
                    )
                } else {
                    Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        Text(
                            text = "‹  ${target.title}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { demoName = null }
                                .padding(16.dp),
                        )
                        DemoHost(target, choice, onChoice = { choice = it }, systemReduced)
                    }
                }
            }
        }
    }
}

@Composable
private fun Home(choice: ReducedChoice, onChoice: (ReducedChoice) -> Unit, systemReduced: Boolean, onOpen: (Demo) -> Unit) {
    val demos = Demo.entries
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding().testTag("demo-list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.padding(bottom = 8.dp)) {
                Text("Motion playground", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "System reduced motion: $systemReduced",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    ReducedChoice.entries.forEach {
                        FilterChip(selected = choice == it, onClick = { onChoice(it) }, label = { Text(it.label) })
                    }
                }
            }
        }
        itemsIndexed(demos) { index, demo ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo-${demo.name}")
                    .staggerReveal(index, demos.size)
                    .pressFeedback()
                    .clickable { onOpen(demo) },
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(demo.title, style = MaterialTheme.typography.titleMedium)
                    Text(demo.subtitle, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun DemoHost(demo: Demo, choice: ReducedChoice, onChoice: (ReducedChoice) -> Unit, systemReduced: Boolean) {
    when (demo) {
        Demo.Presets -> PresetsGalleryDemo()
        Demo.SearchHero -> SearchHeroDemo()
        Demo.ImageHero -> ImageHeroDemo()
        Demo.SharedBounds -> SharedBoundsDemo()
        Demo.ContainerTransform -> ContainerTransformDemo()
        Demo.BottomSheet -> BottomSheetDemo()
        Demo.Chips -> ChipsDemo()
        Demo.Favourite -> FavouriteDemo()
        Demo.Tabs -> TabsDemo()
        Demo.Expandable -> ExpandableDemo()
        Demo.Shimmer -> ShimmerDemo()
        Demo.AnimatedList -> AnimatedListDemo()
        Demo.Navigation -> NavigationDemo()
        Demo.PredictiveBack -> PredictiveBackDemo()
        Demo.ReducedMotion -> ReducedMotionDemo(choice, onChoice, systemReduced)
    }
}
