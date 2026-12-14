// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion.playground

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.bruno0416.motion.SelectionMotion
import io.github.bruno0416.motion.animateSelectionPosition
import io.github.bruno0416.motion.animateToPageExactly
import io.github.bruno0416.motion.isReducedMotion
import io.github.bruno0416.motion.rememberSelectionSettleSpec
import io.github.bruno0416.motion.selectionPosition
import kotlinx.coroutines.launch

/**
 * Animated tabs: one [androidx.compose.foundation.pager.PagerState] drives the indicator, the tab
 * emphasis and the pages, so they never disagree. Below, a segmented control without a pager uses
 * [animateSelectionPosition]. Every frame-dependent value is read in draw or layer blocks.
 */
@Composable
fun TabsDemo() {
    val tabs = listOf("Recent", "Popular", "Saved", "Shared")
    val pager = rememberPagerState { tabs.size }
    val settle = rememberSelectionSettleSpec()
    val scope = rememberCoroutineScope()
    val stretch = SelectionMotion.stretch(isReducedMotion())
    val indicator = MaterialTheme.colorScheme.primaryContainer
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(48.dp)
                .drawBehind {
                    val w = size.width / tabs.size
                    val span = SelectionMotion.span(pager.selectionPosition(), tabs.size, stretch, { it * w }, { (it + 1) * w })
                    drawRoundRect(indicator, Offset(span.start, 0f), Size(span.width, size.height), CornerRadius(size.height / 2))
                },
        ) {
            tabs.forEachIndexed { i, label ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("tab-$i")
                        .clickable { scope.launch { pager.animateToPageExactly(i, settle) } }
                        .graphicsLayer { alpha = 0.55f + 0.45f * SelectionMotion.weight(pager.selectionPosition(), i) },
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = MaterialTheme.typography.labelLarge) }
            }
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().weight(1f),
            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = settle),
        ) { page ->
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                GradientArt(page + 5, Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)))
                Text(
                    tabs[page],
                    Modifier.align(Alignment.BottomStart).padding(20.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
        SegmentedDemo(stretch)
    }
}

@Composable
private fun SegmentedDemo(stretch: Float) {
    val options = listOf("Day", "Week", "Month")
    var selected by remember { mutableIntStateOf(0) }
    val position = animateSelectionPosition(selected)
    val indicator = MaterialTheme.colorScheme.primary
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Segmented control without a pager (expressive spring, small overshoot)", style = MaterialTheme.typography.bodySmall)
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .drawBehind {
                    val w = size.width / options.size
                    val span = SelectionMotion.span(position.value, options.size, stretch, { it * w }, { (it + 1) * w })
                    drawRoundRect(indicator.copy(alpha = 0.25f), Offset(span.start, 0f), Size(span.width, size.height), CornerRadius(size.height / 2))
                },
        ) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().testTag("segment-$i").clickable { selected = i },
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}
