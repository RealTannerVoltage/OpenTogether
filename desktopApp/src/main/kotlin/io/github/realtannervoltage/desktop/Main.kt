package io.github.realtannervoltage.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.ui.AppPreferences
import io.github.realtannervoltage.shared.ui.NodeScreen
import io.github.realtannervoltage.shared.ui.OpenTogetherTheme
import java.awt.Cursor
import java.awt.Frame
import java.awt.Point
import java.awt.Rectangle
import java.awt.Window
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

// the strip we draw instead of whatever windows or the wm came up with
private val ChromeHeight = 44.dp
private val ChromeButtonWidth = 46.dp
// corners get flattened when the window goes full bleed, nobody sees them there
private val FloatingCorner = 12.dp
// undecorated means no os resize borders, so we draw invisible grips instead
private val GripSize = 5.dp
private val CornerGripSize = 12.dp
private val MinWindowSize = DpSize(420.dp, 320.dp)
private val CloseRed = Color(0xFFE81123)

/**
 * The drag brain shared by the chrome bar and the in-app top bar. On drag
 * start it asks the window manager to move the window the native EWMH way,
 * then keeps dragging manually with setLocation until the WM actually takes
 * over. Fluxbox ignores the EWMH request while our pointer grab is active,
 * so trusting the "sent" answer kills the drag; watching whether the window
 * moves on its own is the only honest signal.
 */
private fun Modifier.titleBarGestures(window: Window, onDoubleClick: () -> Unit): Modifier =
    pointerInput(Unit) {
        var origin: Point? = null
        var lastSet: Point? = null
        var wmTookOver = false
        detectDragGestures(
            onDragStart = {
                origin = window.location
                lastSet = null
                wmTookOver = false
                X11WindowMove.requestMove(window)
            },
            onDrag = { change, amount ->
                change.consume()
                val start = origin ?: return@detectDragGestures
                if (wmTookOver) return@detectDragGestures
                // the window moved without us setting it, so the wm grabbed
                // the drag and our coordinates are fiction from here on
                if (lastSet != null && window.location != lastSet) {
                    wmTookOver = true
                    return@detectDragGestures
                }
                val next = Point(
                    (start.x + amount.x).roundToInt(),
                    (start.y + amount.y).roundToInt(),
                )
                window.setLocation(next)
                lastSet = next
            },
            onDragEnd = { wmTookOver = false },
            onDragCancel = { wmTookOver = false },
        )
    }
        .pointerInput(Unit) {
            // double click on the bar does what every other title bar does,
            // muscle memory is sacred
            detectTapGestures(onDoubleTap = { onDoubleClick() })
        }

fun main() = application {
    val baseDir = desktopBaseDir()
    // pull app settings in before composing so the theme override is
    // already in force for the first frame
    AppPreferences.load(baseDir)
    val officialBuild = isOfficialDesktopBuild()
    val state = rememberWindowState(width = 780.dp, height = 640.dp)

    Window(
        onCloseRequest = {
            // Don't leave a half-alive node behind when the window closes.
            NodeEngine.stop()
            exitApplication()
        },
        title = "OpenTogether",
        state = state,
        // fire the os chrome and hire our own: undecorated drops the title
        // bar, transparent lets the rounded corners show the desktop behind
        undecorated = true,
        transparent = true,
    ) {
        // handed to NodeScreen so its app bar drags the window too; the
        // whole top of the window should feel like one big title bar
        val topBarDrag = Modifier.titleBarGestures(window) { toggleMaximized(state) }
        OpenTogetherTheme {
            Box(Modifier.fillMaxSize()) {
                // the clip is what makes the app itself curved; maximized
                // windows hug the screen edges, corners there would just
                // eat screen real estate
                val corner = if (state.placement == WindowPlacement.Floating) FloatingCorner else 0.dp
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        WindowChrome(state, dragModifier = topBarDrag, onClose = { NodeEngine.stop(); exitApplication() })
                        NodeScreen(
                            baseDir = baseDir,
                            startBroadcast = { settings -> NodeEngine.start(baseDir, settings, PrintlnNodeLogger) },
                            stopBroadcast = { NodeEngine.stop() },
                            officialBuild = officialBuild,
                            topBarModifier = topBarDrag,
                        )
                    }
                }
                // grips go last so they win hit testing over everything,
                // including the top corners of the chrome buttons
                WindowResizeGrips(state)
            }
        }
    }
}

@Composable
private fun WindowScope.WindowChrome(state: WindowState, dragModifier: Modifier, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ChromeHeight)
            .background(MaterialTheme.colorScheme.surface),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = dragModifier.weight(1f).height(ChromeHeight),
            contentAlignment = Alignment.CenterStart,
        ) {
            androidx.compose.material3.Text(
                "OpenTogether",
                modifier = Modifier.padding(start = 14.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val neutralHover = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        // WindowScope.window is a plain java.awt.Window; the real object is a
        // ComposeWindow, which is a JFrame, which knows how to iconify
        ChromeButton(onClick = { (window as ComposeWindow).setState(Frame.ICONIFIED) }, hoverColor = neutralHover) {
            ChromeIcon(Icons.Rounded.Minimize, hovered = it)
        }
        ChromeButton(onClick = { toggleMaximized(state) }, hoverColor = neutralHover) {
            ChromeIcon(
                if (state.placement == WindowPlacement.Maximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                hovered = it,
            )
        }
        ChromeButton(onClick = onClose, hoverColor = CloseRed) {
            // on the red hover the gray icon would vanish, so it goes white
            ChromeIcon(Icons.Rounded.Close, hovered = it, tintOverride = if (it) Color.White else null)
        }
    }
}

@Composable
private fun ChromeIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    hovered: Boolean,
    tintOverride: Color? = null,
) {
    Icon(
        icon,
        contentDescription = null,
        tint = tintOverride ?: MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
private fun ChromeButton(
    onClick: () -> Unit,
    hoverColor: Color,
    glyph: @Composable (hovered: Boolean) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        modifier = Modifier
            .size(ChromeButtonWidth, ChromeHeight)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .background(if (hovered) hoverColor else Color.Transparent),
        contentAlignment = Alignment.Center,
    ) {
        glyph(hovered)
    }
}

private fun toggleMaximized(state: WindowState) {
    state.placement = if (state.placement == WindowPlacement.Floating) {
        WindowPlacement.Maximized
    } else {
        WindowPlacement.Floating
    }
}

private enum class Grip(val cursor: Int) {
    N(Cursor.N_RESIZE_CURSOR),
    S(Cursor.S_RESIZE_CURSOR),
    E(Cursor.E_RESIZE_CURSOR),
    W(Cursor.W_RESIZE_CURSOR),
    NE(Cursor.NE_RESIZE_CURSOR),
    NW(Cursor.NW_RESIZE_CURSOR),
    SE(Cursor.SE_RESIZE_CURSOR),
    SW(Cursor.SW_RESIZE_CURSOR),
}

@Composable
private fun WindowScope.WindowResizeGrips(state: WindowState) {
    // a maximized window has nowhere to grow, grips would just be lies
    if (state.placement != WindowPlacement.Floating) return
    val density = androidx.compose.ui.platform.LocalDensity.current

    @Composable
    fun Grip(grip: Grip, modifier: Modifier) {
        val icon = remember(grip) { PointerIcon(Cursor.getPredefinedCursor(grip.cursor)) }
        Box(
            modifier
                .pointerHoverIcon(icon)
                .pointerInput(grip) {
                    var startBounds: Rectangle? = null
                    detectDragGestures(
                        onDragStart = { startBounds = window.bounds },
                        onDrag = { change, amount ->
                            change.consume()
                            val b = startBounds ?: return@detectDragGestures
                            val touchesE = grip == Grip.E || grip == Grip.NE || grip == Grip.SE
                            val touchesW = grip == Grip.W || grip == Grip.NW || grip == Grip.SW
                            val touchesS = grip == Grip.S || grip == Grip.SE || grip == Grip.SW
                            val touchesN = grip == Grip.N || grip == Grip.NE || grip == Grip.NW
                            var w = b.width + if (touchesE) amount.x else if (touchesW) -amount.x else 0f
                            var h = b.height + if (touchesS) amount.y else if (touchesN) -amount.y else 0f
                            // don't let anyone shrink the app into oblivion
                            val minW = with(density) { MinWindowSize.width.toPx() }
                            val minH = with(density) { MinWindowSize.height.toPx() }
                            w = max(minW, w)
                            h = max(minH, h)
                            // dragging the west or north edge moves the window
                            // so the opposite side stays put, like the real thing
                            val x = b.x + if (touchesW) (b.width - w) else 0f
                            val y = b.y + if (touchesN) (b.height - h) else 0f
                            window.bounds = Rectangle(x.toInt(), y.toInt(), w.toInt(), h.toInt())
                            // keep the compose state in the loop or it will
                            // fight us on the next recomposition
                            with(density) { state.size = DpSize(w.toDp(), h.toDp()) }
                        },
                    )
                },
        )
    }

    Box(Modifier.fillMaxSize()) {
        Grip(Grip.N, Modifier.align(Alignment.TopCenter).fillMaxWidth().height(GripSize))
        Grip(Grip.S, Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(GripSize))
        Grip(Grip.E, Modifier.align(Alignment.CenterEnd).width(GripSize).fillMaxHeight())
        Grip(Grip.W, Modifier.align(Alignment.CenterStart).width(GripSize).fillMaxHeight())
        Grip(Grip.NE, Modifier.align(Alignment.TopEnd).size(CornerGripSize))
        Grip(Grip.NW, Modifier.align(Alignment.TopStart).size(CornerGripSize))
        Grip(Grip.SE, Modifier.align(Alignment.BottomEnd).size(CornerGripSize))
        Grip(Grip.SW, Modifier.align(Alignment.BottomStart).size(CornerGripSize))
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
