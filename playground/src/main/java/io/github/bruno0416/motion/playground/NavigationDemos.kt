// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.bruno0416.motion.MotionNavigation
import io.github.bruno0416.motion.PredictiveBackScale
import io.github.bruno0416.motion.SharedAxis
import io.github.bruno0416.motion.animateProgress
import io.github.bruno0416.motion.isReducedMotion
import io.github.bruno0416.motion.popOnChange
import io.github.bruno0416.motion.pressFeedback

private enum class NavKind(val label: String) { FadeThrough("Fade through"), X("Axis X"), Y("Axis Y"), Z("Axis Z") }

@Composable
fun NavigationDemo() {
    var kind by remember { mutableStateOf(NavKind.X) }
    var page by remember { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }
    val reduced = isReducedMotion()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NavKind.entries.forEach { FilterChip(kind == it, { kind = it }, { Text(it.label) }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { forward = false; page-- }, enabled = page > 0) { Text("Back") }
            Button(onClick = { forward = true; page++ }) { Text("Forward") }
        }
        AnimatedContent(
            targetState = page,
            modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(24.dp)),
            transitionSpec = {
                when (kind) {
                    NavKind.FadeThrough -> MotionNavigation.fadeThrough(reduced)
                    NavKind.X -> MotionNavigation.sharedAxis(SharedAxis.X, forward, reduced)
                    NavKind.Y -> MotionNavigation.sharedAxis(SharedAxis.Y, forward, reduced)
                    NavKind.Z -> MotionNavigation.sharedAxis(SharedAxis.Z, forward, reduced)
                }
            },
            label = "navDemo",
        ) { p ->
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Text("Screen $p", style = MaterialTheme.typography.headlineLarge)
            }
        }
    }
}

@Composable
fun PredictiveBackDemo() {
    var overlay by remember { mutableStateOf(false) }
    var opened by remember { mutableIntStateOf(0) }
    var committed by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Open the overlay, then swipe back slowly (gesture navigation, Android 14+ with predictive back enabled in developer options). The screen scales to 0.9 with 28 dp corners.")
            Text("Cancellation: move the finger back to the edge and release; the overlay springs back to rest (Snappy, no overshoot) and stays open. Completion: release past the threshold; onBack closes it.")
            // PredictiveBackScale reports only the commit (onBack); a cancel is visible, not counted.
            Text("Opened: $opened   Completed (onBack): $committed")
            Button(onClick = { overlay = true; opened++ }, Modifier.testTag("open-overlay")) { Text("Open overlay") }
        }
        if (overlay) {
            PredictiveBackScale(onBack = { overlay = false; committed++ }, modifier = Modifier.fillMaxSize().testTag("overlay")) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Overlay", style = MaterialTheme.typography.headlineMedium)
                        Button(onClick = { overlay = false }) { Text("Close") }
                    }
                }
            }
        }
    }
}

@Composable
fun ReducedMotionDemo(choice: ReducedChoice, onChoice: (ReducedChoice) -> Unit, systemReduced: Boolean) {
    val reduced = isReducedMotion()
    var toggled by remember { mutableStateOf(false) }
    val progress by animateProgress(if (toggled) 1f else 0f)
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("System setting (animator duration scale 0): $systemReduced")
        Text("Effective: ${if (reduced) "reduced motion" else "full motion"}", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReducedChoice.entries.forEach { FilterChip(choice == it, { onChoice(it) }, { Text(it.label) }) }
        }
        Text("Reduced: springs are critically damped, hero becomes a 150 ms crossfade, stagger and shimmer are off, pops are skipped.")
        Box(
            Modifier
                .size(80.dp)
                .popOnChange(toggled)
                .pressFeedback()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable { toggled = !toggled },
        )
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            Box(Modifier.fillMaxWidth(progress).height(8.dp).background(MaterialTheme.colorScheme.primary))
        }
    }
}
