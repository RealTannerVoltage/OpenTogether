package io.github.realtannervoltage.desktop

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.node.NodeScreen
import java.io.File

fun main() = application {
    val baseDir = desktopBaseDir()

    Window(
        onCloseRequest = {
            // Don't leave a half-alive node behind when the window closes.
            NodeEngine.stop()
            exitApplication()
        },
        title = "OpenTogether",
    ) {
        DesktopTheme {
            NodeScreen(
                baseDir = baseDir,
                startBroadcast = { settings -> NodeEngine.start(baseDir, settings, PrintlnNodeLogger) },
                stopBroadcast = { NodeEngine.stop() },
            )
        }
    }
}

/**
 * Settings and broadcaster cache go where the platform expects them:
 * ~/.config/opentogether on Linux and friends, %LOCALAPPDATA%\OpenTogether
 * on Windows.
 */
private fun desktopBaseDir(): File {
    val os = System.getProperty("os.name").lowercase()
    return if (os.contains("windows")) {
        val localAppData = System.getenv("LOCALAPPDATA")
            ?: (System.getProperty("user.home") + File.separator + "AppData" + File.separator + "Local")
        File(localAppData, "OpenTogether")
    } else {
        File(System.getProperty("user.home"), ".config/opentogether")
    }
}

@Composable
private fun DesktopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(),
        content = content,
    )
}
