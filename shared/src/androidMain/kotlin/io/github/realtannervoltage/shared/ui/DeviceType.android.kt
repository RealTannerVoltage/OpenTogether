package io.github.realtannervoltage.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

@Composable
internal actual fun deviceType(): String {
    val configuration = LocalConfiguration.current
    return if (configuration.smallestScreenWidthDp >= 600) "tablet" else "phone"
}
