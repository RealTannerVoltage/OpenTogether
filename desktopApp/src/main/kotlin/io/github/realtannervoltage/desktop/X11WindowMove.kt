package io.github.realtannervoltage.desktop

import com.sun.jna.NativeLong
import com.sun.jna.platform.unix.X11
import java.awt.MouseInfo
import java.awt.Window

/**
 * Asks the window manager to move the window for us by sending an EWMH
 * _NET_WM_MOVERESIZE client message. This is how real title bars do it, and
 * it is the only way that works on WMs like fluxbox where teleporting the
 * window with setLocation every mouse move turns into a wrestling match.
 *
 * Only talks to X11. If anything goes wrong (no X display, weird peer, wayland
 * being wayland) it returns false and the caller falls back to manual dragging.
 */
object X11WindowMove {
    // direction 8 in the EWMH spec means "the whole window, thanks"
    private const val MOVE_DIRECTION = 8
    private const val SUBSTRUCTURE_REDIRECT_MASK = 1L shl 20
    private const val SUBSTRUCTURE_NOTIFY_MASK = 1L shl 19

    fun requestMove(window: Window): Boolean {
        // no point opening an X display on windows or macos
        if (!System.getProperty("os.name").lowercase().contains("linux")) return false
        return try {
            val x11 = X11.INSTANCE
            val display = x11.XOpenDisplay(null) ?: return false
            try {
                // JNA fishes the raw X window id out of the awt peer with
                // native code, no module shenanigans required
                val windowId = com.sun.jna.Native.getWindowID(window)
                if (windowId == 0L) return false

                val root = x11.XDefaultRootWindow(display)
                val atom = x11.XInternAtom(display, "_NET_WM_MOVERESIZE", false)
                if (atom == null || atom == X11.Atom.None) return false

                // the WM wants the message in root coordinates, and the
                // pointer position is what it uses to grab the drag
                val pointer = MouseInfo.getPointerInfo()?.location ?: return false

                val message = X11.XClientMessageEvent()
                message.type = X11.ClientMessage
                message.window = X11.Window(windowId)
                message.message_type = atom
                message.format = 32
                message.data.l = arrayOf(
                    NativeLong(pointer.x.toLong()),
                    NativeLong(pointer.y.toLong()),
                    NativeLong(MOVE_DIRECTION.toLong()),
                    NativeLong(0),
                    NativeLong(0),
                )
                message.data.setType("l")
                message.write()

                val event = X11.XEvent()
                event.writeField("xclient", message)

                val sent = x11.XSendEvent(
                    display,
                    root,
                    0,
                    NativeLong(SUBSTRUCTURE_REDIRECT_MASK or SUBSTRUCTURE_NOTIFY_MASK),
                    event,
                )
                x11.XFlush(display)
                sent != 0
            } finally {
                x11.XCloseDisplay(display)
            }
        } catch (t: Throwable) {
            false
        }
    }
}
