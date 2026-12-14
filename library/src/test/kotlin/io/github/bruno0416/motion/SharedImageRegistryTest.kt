// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedImageRegistryTest {
    private val tile = Rect(0f, 100f, 400f, 700f)

    @Test
    fun disposingAReplacedAnchorKeepsTheNewAnchorsBounds() {
        // A scene re-entering composition publishes the same tile, at the same bounds, before
        // the old instance of that tile is disposed.
        val registry = SharedImageRegistry()
        val old = Any()
        val new = Any()
        registry.update("k", tile, old)
        registry.update("k", tile, new)
        registry.remove("k", old)
        assertEquals(tile, registry.boundsOf("k"))
    }

    @Test
    fun theCurrentAnchorWithdrawsItsBounds() {
        val registry = SharedImageRegistry()
        val owner = Any()
        registry.update("k", tile, owner)
        registry.remove("k", owner)
        assertNull(registry.boundsOf("k"))
    }

    @Test
    fun anAnchorThatNeverPublishedDoesNotWithdrawAnother() {
        val registry = SharedImageRegistry()
        registry.update("k", tile, Any())
        registry.remove("k", Any())
        assertEquals(tile, registry.boundsOf("k"))
    }
}
