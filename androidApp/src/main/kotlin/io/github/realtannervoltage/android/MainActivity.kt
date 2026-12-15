package io.github.realtannervoltage.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.realtannervoltage.android.node.BroadcastNodeService
import io.github.realtannervoltage.android.node.NodeLogger
import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.ui.AppPreferences
import io.github.realtannervoltage.shared.ui.NodeScreen
import io.github.realtannervoltage.shared.ui.OpenTogetherTheme
import io.github.realtannervoltage.shared.ui.isOfficialFingerprint
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val baseDir = File(filesDir, "")
        // load app settings before composing so the theme override is
        // already in force for the first frame
        AppPreferences.load(baseDir)
        val officialBuild = isOfficialFingerprint(appSigningFingerprint(this))
        val appVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (t: Throwable) {
            null
        }
        setContent {
            OpenTogetherTheme {
                NodeScreen(
                    baseDir = baseDir,
                    officialBuild = officialBuild,
                    appVersion = appVersion,
                    startBroadcast = { settings ->
                        BroadcastNodeService.start(this)
                        NodeEngine.start(baseDir, settings, NodeLogger)
                    },
                    stopBroadcast = {
                        NodeEngine.stop()
                        BroadcastNodeService.stop(this)
                    },
                )
            }
        }
    }
}
