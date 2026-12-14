// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.bruno0416.motion.AnimatedSelection
import io.github.bruno0416.motion.ExpandCollapse
import io.github.bruno0416.motion.MotionPreset
import io.github.bruno0416.motion.ShimmerHost
import io.github.bruno0416.motion.SkeletonCrossfade
import io.github.bruno0416.motion.animateEffect
import io.github.bruno0416.motion.animateProgress
import io.github.bruno0416.motion.animateShape
import io.github.bruno0416.motion.motionItem
import io.github.bruno0416.motion.popOnChange
import io.github.bruno0416.motion.pressFeedback
import io.github.bruno0416.motion.rememberMotionSpec
import io.github.bruno0416.motion.shimmer
import io.github.bruno0416.motion.staggerReveal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetDemo() {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("The sheet keeps its Material motion; only the content reveal uses the library.")
        Button(onClick = { open = true }, Modifier.padding(top = 16.dp)) { Text("Open sheet") }
    }
    if (open) {
        ModalBottomSheet(onDismissRequest = { open = false }, sheetState = rememberModalBottomSheetState()) {
            val rows = listOf("Edit", "Duplicate", "Move", "Share", "Details")
            Column(Modifier.padding(bottom = 32.dp)) {
                rows.forEachIndexed { i, label ->
                    Text(
                        label,
                        Modifier
                            .fillMaxWidth()
                            .staggerReveal(i, rows.size)
                            .clickable { open = false }
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ChipsDemo() {
    val labels = listOf("Nature", "Abstract", "Space", "Minimal", "City", "Dark")
    val selected = remember { mutableStateListOf("Space") }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Corner radius, colour and the leading mark are animated from the Smooth preset.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.take(3).forEach { l -> MotionChip(l, l in selected) { if (l in selected) selected.remove(l) else selected.add(l) } }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.drop(3).forEach { l -> MotionChip(l, l in selected) { if (l in selected) selected.remove(l) else selected.add(l) } }
        }
    }
}

@Composable
private fun MotionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val spec = rememberMotionSpec(MotionPreset.Smooth)
    val color by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        spec.effects(),
        label = "chipColor",
    )
    val shape = animateShape(if (selected) 12.dp else 20.dp)
    Row(
        Modifier
            .pressFeedback()
            .clip(shape)
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedSelection(
            selected = selected,
            selectedContent = { Text("✓ ", style = MaterialTheme.typography.labelLarge) },
            unselectedContent = { Box(Modifier.size(0.dp)) },
        )
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun FavouriteDemo() {
    var fav by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Tap the heart. A quick tap sequence keeps reversing from the current scale.")
        Box(
            Modifier
                .size(72.dp)
                .popOnChange(fav)
                .pressFeedback()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable { fav = !fav },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedSelection(
                selected = fav,
                selectedContent = { Text("♥", color = Color(0xFFE53935), style = MaterialTheme.typography.headlineMedium) },
                unselectedContent = { Text("♡", style = MaterialTheme.typography.headlineMedium) },
            )
        }
        val progress by animateProgress(if (fav) 1f else 0f)
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(progress).height(8.dp).background(MaterialTheme.colorScheme.primary))
        }
    }
}

@Composable
fun ExpandableDemo() {
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateEffect(if (expanded) 180f else 0f)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable { expanded = !expanded }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Details", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("⌄", Modifier.graphicsLayer { rotationZ = rotation })
        }
        ExpandCollapse(visible = expanded) {
            Column(Modifier.padding(16.dp)) {
                repeat(4) { Text("Property ${it + 1}: value", Modifier.padding(vertical = 4.dp)) }
            }
        }
        Text("Content below moves with the section.", Modifier.padding(top = 16.dp))
    }
}

@Composable
fun ShimmerDemo() {
    var loading by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(loading, { loading = it })
            Text("  Loading")
        }
        ShimmerHost(active = loading) {
            SkeletonCrossfade(isLoading = loading, skeleton = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(4) { SkeletonRow() }
                }
            }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(4) { i ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(64.dp)) {
                            GradientArt(i, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
                            Text("  Loaded item ${i + 1}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonRow() {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
    Row(Modifier.height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(base).shimmer(highlight))
        Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(width = 180.dp, height = 14.dp).clip(RoundedCornerShape(7.dp)).background(base).shimmer(highlight))
            Box(Modifier.size(width = 110.dp, height = 12.dp).clip(RoundedCornerShape(6.dp)).background(base).shimmer(highlight))
        }
    }
}

@Composable
fun AnimatedListDemo() {
    var next by remember { mutableIntStateOf(6) }
    val items = remember { mutableStateListOf(*Array(6) { it }) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { items.add(0, next++) }) { Text("Add") }
            Button(onClick = { if (items.isNotEmpty()) items.removeAt(items.size / 2) }) { Text("Remove") }
            Button(onClick = { items.shuffle() }) { Text("Shuffle") }
        }
        LazyColumn(Modifier.fillMaxSize().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it }) { id ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(motionItem())
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable { items.remove(id) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GradientArt(id, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                    Text("  Item $id (tap to remove)")
                }
            }
        }
    }
}
