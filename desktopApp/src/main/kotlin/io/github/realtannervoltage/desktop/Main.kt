package io.github.realtannervoltage.desktop

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.ui.NodeScreen
import io.github.realtannervoltage.shared.ui.OpenTogetherTheme
import java.io.File

fun main() = application {
    val baseDir = desktopBaseDir()
    val officialBuild = isOfficialDesktopBuild()

    Window(
        onCloseRequest = {
            // Don't leave a half-alive node behind when the window closes.
            NodeEngine.stop()
            exitApplication()
        },
        title = "OpenTogether",
    ) {
        OpenTogetherTheme {
            NodeScreen(
                baseDir = baseDir,
                startBroadcast = { settings -> NodeEngine.start(baseDir, settings, PrintlnNodeLogger) },
                stopBroadcast = { NodeEngine.stop() },
                officialBuild = officialBuild,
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
