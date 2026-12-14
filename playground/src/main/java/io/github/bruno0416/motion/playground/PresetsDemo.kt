// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.bruno0416.motion.MotionPreset
import io.github.bruno0416.motion.isReducedMotion
import io.github.bruno0416.motion.rememberMotionSpec

private enum class Direction(val label: String, val dx: Float, val dy: Float) {
    Right("Right", 1f, 0f), Left("Left", -1f, 0f), Down("Down", 0f, 1f), Up("Up", 0f, -1f)
}

@Composable
fun PresetsGalleryDemo() {
    var toggled by remember { mutableStateOf(false) }
    var preset by remember { mutableStateOf(MotionPreset.Smooth) }
    var custom by remember { mutableStateOf(false) }
    var duration by remember { mutableFloatStateOf(300f) }
    var stiffness by remember { mutableFloatStateOf(700f) }
    var damping by remember { mutableFloatStateOf(0.75f) }
    var scale by remember { mutableFloatStateOf(0.6f) }
    var alpha by remember { mutableFloatStateOf(0.4f) }
    var useSpring by remember { mutableStateOf(true) }
    var direction by remember { mutableStateOf(Direction.Right) }
    val reduced = isReducedMotion()
    val spec = rememberMotionSpec(preset)

    val progress by animateFloatAsState(
        targetValue = if (toggled) 1f else 0f,
        animationSpec = when {
            custom && useSpring -> spring(if (reduced) 1f else damping, stiffness)
            custom -> tween(if (reduced) minOf(duration.toInt(), 150) else duration.toInt())
            else -> spec.spatial()
        },
        label = "galleryProgress",
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Tap Play repeatedly, also mid-flight: every animation reverses from where it is.", style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { toggled = !toggled }) { Text("Play") }
            Text("reduced = $reduced", Modifier.padding(top = 12.dp))
        }

        // Live preview box.
        Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(56.dp)
                    .graphicsLayer {
                        translationX = direction.dx * progress * 100.dp.toPx()
                        translationY = direction.dy * progress * 40.dp.toPx()
                        val s = lerp(1f, scale, progress)
                        scaleX = s
                        scaleY = s
                        this.alpha = lerp(1f, alpha, progress)
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        Text("Preset", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionPreset.entries.forEach {
                FilterChip(selected = preset == it, onClick = { preset = it }, label = { Text(it.name) })
            }
        }
        Text(
            "spatial: " + (spec.spatialStiffness?.let { "spring ${it.toInt()} / ${spec.spatialDamping}" }
                ?: "tween ${spec.spatialDurationMillis} ms") + "   effects: ${spec.effectsDurationMillis} ms",
            style = MaterialTheme.typography.bodySmall,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = custom, onCheckedChange = { custom = it })
            Text("  Custom spec (sliders)")
        }
        if (custom) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = useSpring, onCheckedChange = { useSpring = it })
                Text("  ${if (useSpring) "Spring" else "Tween"}")
            }
            if (useSpring) {
                Labeled("Stiffness ${stiffness.toInt()}") { Slider(stiffness, { stiffness = it }, valueRange = 100f..3000f) }
                Labeled("Damping ratio ${"%.2f".format(damping)}") { Slider(damping, { damping = it }, valueRange = 0.2f..1.5f) }
            } else {
                Labeled("Duration ${duration.toInt()} ms") { Slider(duration, { duration = it }, valueRange = 0f..1000f) }
            }
        }
        Labeled("Scale at end ${"%.2f".format(scale)}") { Slider(scale, { scale = it }, valueRange = 0.4f..1.6f) }
        Labeled("Alpha at end ${"%.2f".format(alpha)}") { Slider(alpha, { alpha = it }, valueRange = 0f..1f) }
        Text("Direction", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Direction.entries.forEach {
                FilterChip(selected = direction == it, onClick = { direction = it }, label = { Text(it.label) })
            }
        }

        Text("All presets at once", style = MaterialTheme.typography.titleSmall)
        MotionPreset.entries.forEach { p -> PresetTrack(p, toggled) }
    }
}

@Composable
private fun Labeled(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        content()
    }
}

@Composable
private fun PresetTrack(preset: MotionPreset, toggled: Boolean) {
    val spec = rememberMotionSpec(preset)
    val position by animateFloatAsState(if (toggled) 1f else 0f, spec.spatial(), label = "track")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(preset.name, Modifier.width(96.dp), style = MaterialTheme.typography.labelMedium)
        Box(Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(
                Modifier
                    .size(20.dp)
                    .align(Alignment.CenterStart)
                    .graphicsLayer { translationX = 2.dp.toPx() + position * TrackTravel.toPx() }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

private val TrackTravel = 170.dp
