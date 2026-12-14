package io.github.realtannervoltage.desktop

import com.rtm516.mcxboxbroadcast.core.Logger
import io.github.realtannervoltage.shared.node.NodeEngine

/**
 * Desktop stand-in for the phone's Logcat logger: stdout for the terminal,
 * plus the on-screen log so the UI still tells you what's going on.
 */
object PrintlnNodeLogger : Logger {
    override fun info(message: String) {
        println(message)
        NodeEngine.appendLog(message)
    }

    override fun warn(message: String) {
        println("WARN: $message")
        NodeEngine.appendLog("WARN: $message")
    }

    override fun error(message: String) {
        System.err.println(message)
        NodeEngine.appendLog("ERROR: $message")
    }

    override fun error(message: String, ex: Throwable) {
        System.err.println(message)
        ex.printStackTrace()
        NodeEngine.appendLog("ERROR: $message (${ex.message ?: ex.javaClass.simpleName})")
    }

    override fun debug(message: String) {
        println("DEBUG: $message")
    }

    override fun prefixed(prefixString: String): Logger = PrefixedLogger(prefixString, this)

    private class PrefixedLogger(
        private val prefix: String,
        private val parent: Logger,
    ) : Logger by parent {
        override fun info(message: String) = parent.info("[$prefix] $message")
        override fun warn(message: String) = parent.warn("[$prefix] $message")
        override fun error(message: String) = parent.error("[$prefix] $message")
        override fun error(message: String, ex: Throwable) = parent.error("[$prefix] $message", ex)
        override fun debug(message: String) = parent.debug("[$prefix] $message")
        override fun prefixed(prefixString: String): Logger = PrefixedLogger("$prefix/$prefixString", parent)
    }
}
