package io.github.realtannervoltage.shared.ui

import androidx.compose.runtime.Composable

/**
 * What we call the device the app runs on, for user-facing copy. Android
 * picks phone or tablet from the smallest screen width; desktop is always
 * a PC, since it wears a keyboard like a badge of honor.
 */
@Composable
internal expect fun deviceType(): String
