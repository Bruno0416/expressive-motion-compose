// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.bruno0416.motion.MotionSharedLayout
import io.github.bruno0416.motion.MotionTokens
import io.github.bruno0416.motion.MotionTransitions
import io.github.bruno0416.motion.ProvideHeroVisibility
import io.github.bruno0416.motion.heroBounds
import io.github.bruno0416.motion.heroElement
import io.github.bruno0416.motion.isReducedMotion
import io.github.bruno0416.motion.pressFeedback
import io.github.bruno0416.motion.staggerReveal

/** A locally drawn picture: a two-colour gradient with a few soft circles. No network, no assets. */
@Composable
fun GradientArt(seed: Int, modifier: Modifier = Modifier) {
    val hue = (seed * 47f) % 360f
    val a = Color.hsv(hue, 0.55f, 0.95f)
    val b = Color.hsv((hue + 70f) % 360f, 0.7f, 0.55f)
    Canvas(modifier.background(Brush.linearGradient(listOf(a, b)))) {
        val r = size.minDimension
        drawCircle(Color.White.copy(alpha = 0.18f), r * 0.28f, Offset(size.width * 0.3f, size.height * 0.3f))
        drawCircle(Color.Black.copy(alpha = 0.12f), r * 0.4f, Offset(size.width * 0.75f, size.height * 0.8f))
    }
}

private fun heroSwap(reduced: Boolean): ContentTransform {
    // The hero modifiers animate the shared part; the rest of each screen only crossfades.
    val ms = if (reduced) MotionTokens.ReducedDuration.Medium else MotionTokens.Duration.Medium
    return fadeIn(tween(ms)) togetherWith fadeOut(tween(ms))
}

@Composable
fun SearchHeroDemo() {
    var searching by rememberSaveable { mutableStateOf(false) }
    val reduced = isReducedMotion()
    BackHandler(searching) { searching = false }
    MotionSharedLayout(Modifier.fillMaxSize()) {
        AnimatedContent(searching, transitionSpec = { heroSwap(reduced) }, label = "searchHero") { open ->
            ProvideHeroVisibility(this) {
                if (!open) {
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .heroBounds("search", MotionTransitions.searchHero(), cornerRadius = 28.dp, counterpartCornerRadius = 0.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { searching = true }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) { Text("Search", style = MaterialTheme.typography.bodyLarge) }
                        Text("Home feed placeholder", Modifier.padding(top = 24.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .heroBounds("search", MotionTransitions.searchHero(), cornerRadius = 0.dp, counterpartCornerRadius = 28.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Text("Search", Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge)
                        val terms = listOf("Nature", "Abstract", "Space", "Minimal", "City", "Dark")
                        terms.forEachIndexed { i, term ->
                            Text(
                                term,
                                Modifier
                                    .fillMaxWidth()
                                    .staggerReveal(i, terms.size)
                                    .clickable { searching = false }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImageHeroDemo() {
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val reduced = isReducedMotion()
    val gridState = rememberLazyGridState()
    BackHandler(selected != null) { selected = null }
    MotionSharedLayout(Modifier.fillMaxSize()) {
        AnimatedContent(selected, transitionSpec = { heroSwap(reduced) }, label = "imageHero") { id ->
            ProvideHeroVisibility(this) {
                if (id == null) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(List(30) { it }) { _, i ->
                            GradientArt(
                                i,
                                Modifier
                                    .aspectRatio(0.6f)
                                    .heroElement("img-$i", MotionTransitions.wallpaperHero(), cornerRadius = 12.dp, counterpartCornerRadius = 0.dp)
                                    .testTag("tile-$i")
                                    .pressFeedback()
                                    .clickable { selected = i },
                            )
                        }
                    }
                } else {
                    GradientArt(
                        id,
                        Modifier
                            .fillMaxSize()
                            .heroElement("img-$id", MotionTransitions.wallpaperHero(), cornerRadius = 0.dp, counterpartCornerRadius = 12.dp)
                            .testTag("viewer")
                            .clickable { selected = null },
                    )
                }
            }
        }
    }
}

@Composable
fun SharedBoundsDemo() {
    var selected by rememberSaveable { mutableStateOf<Int?>(null) }
    val reduced = isReducedMotion()
    val listState = rememberLazyListState()
    BackHandler(selected != null) { selected = null }
    MotionSharedLayout(Modifier.fillMaxSize()) {
        AnimatedContent(selected, transitionSpec = { heroSwap(reduced) }, label = "sharedBounds") { id ->
            ProvideHeroVisibility(this) {
                if (id == null) {
                    LazyColumn(
                        state = listState,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(List(8) { it }) { _, i ->
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .heroBounds("card-$i", MotionTransitions.collectionHero(), cornerRadius = 24.dp, counterpartCornerRadius = 0.dp)
                                    .testTag("card-$i")
                                    .pressFeedback()
                                    .clickable { selected = i },
                            ) {
                                GradientArt(i + 3, Modifier.fillMaxSize())
                                Text("Card ${i + 1}", Modifier.align(Alignment.BottomStart).padding(16.dp), color = Color.White, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .heroBounds("card-$id", MotionTransitions.collectionHero(), cornerRadius = 0.dp, counterpartCornerRadius = 24.dp)
                                .clickable { selected = null },
                        ) {
                            GradientArt(id + 3, Modifier.fillMaxSize())
                            Text("Card ${id + 1}", Modifier.align(Alignment.BottomStart).padding(16.dp), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                        }
                        val rows = List(6) { "Row ${it + 1}" }
                        rows.forEachIndexed { i, label ->
                            Text(label, Modifier.fillMaxWidth().staggerReveal(i, rows.size).padding(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContainerTransformDemo() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val reduced = isReducedMotion()
    BackHandler(expanded) { expanded = false }
    MotionSharedLayout(Modifier.fillMaxSize()) {
        AnimatedContent(expanded, transitionSpec = { heroSwap(reduced) }, label = "containerTransform") { open ->
            ProvideHeroVisibility(this) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.BottomEnd) {
                    if (!open) {
                        Box(
                            Modifier
                                .height(56.dp)
                                .heroBounds("panel", MotionTransitions.containerHero(), cornerRadius = 16.dp, counterpartCornerRadius = 28.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .testTag("compact")
                                .pressFeedback()
                                .clickable { expanded = true }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text("+  New", style = MaterialTheme.typography.labelLarge) }
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .heroBounds("panel", MotionTransitions.containerHero(), cornerRadius = 28.dp, counterpartCornerRadius = 16.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .testTag("expanded")
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("New item", style = MaterialTheme.typography.titleLarge)
                            val rows = listOf("Title", "Description", "Tags")
                            rows.forEachIndexed { i, label ->
                                Text(label, Modifier.fillMaxWidth().staggerReveal(i, rows.size).padding(vertical = 8.dp))
                            }
                            Text(
                                "Close",
                                Modifier.clickable { expanded = false }.padding(vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
