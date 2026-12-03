package io.github.realtannervoltage.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.realtannervoltage.shared.App

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "OpenTogether",
    ) {
        App(defaultHostUrl = "http://127.0.0.1:8765")
    }
}
