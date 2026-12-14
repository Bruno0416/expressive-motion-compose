// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Overrides the reduced-motion decision for a subtree.
 *
 * `null` (the default) means "follow the system": see [isReducedMotion]. Provide `true` or `false`
 * to force the behaviour (for example from a user setting, a test, or a playground toggle).
 */
public val LocalReducedMotion: ProvidableCompositionLocal<Boolean?> = compositionLocalOf { null }

/** Pure mapping used by the library: reduced motion is on when the animator duration scale is 0. */
public fun isReducedMotionScale(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

/** Reads `Settings.Global.ANIMATOR_DURATION_SCALE` and maps it with [isReducedMotionScale]. */
public fun readReducedMotion(context: Context): Boolean =
    isReducedMotionScale(
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    )

/**
 * Whether the system asks for reduced motion (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`).
 *
 * The value is re-read when the host lifecycle resumes and whenever the setting changes, so a toggle
 * in system settings is picked up without recreating the activity. Prefer [isReducedMotion], which
 * also honours [LocalReducedMotion].
 */
@Composable
public fun rememberReducedMotion(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var reduced by remember(context) { mutableStateOf(readReducedMotion(context)) }
    DisposableEffect(context, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) reduced = readReducedMotion(context)
        }
        val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = readReducedMotion(context)
            }
        }
        lifecycle.addObserver(observer)
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            contentObserver,
        )
        onDispose {
            lifecycle.removeObserver(observer)
            context.contentResolver.unregisterContentObserver(contentObserver)
        }
    }
    return reduced
}

/**
 * The effective reduced-motion decision: [LocalReducedMotion] when it is set, otherwise the system
 * setting from [rememberReducedMotion]. Every helper of the library calls this, so callers need no
 * configuration.
 */
@Composable
public fun isReducedMotion(): Boolean = LocalReducedMotion.current ?: rememberReducedMotion()
