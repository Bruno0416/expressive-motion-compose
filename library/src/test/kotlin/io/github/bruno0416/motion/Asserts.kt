// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import org.junit.Assert

internal fun <T> assertEquals(expected: T, actual: T, message: String? = null) =
    Assert.assertEquals(message, expected, actual)

internal fun assertEquals(expected: Float, actual: Float, message: String? = null) =
    Assert.assertEquals(message, expected, actual, 0f)

internal fun assertTrue(value: Boolean, message: String? = null) = Assert.assertTrue(message, value)

internal fun assertFalse(value: Boolean, message: String? = null) = Assert.assertFalse(message, value)
