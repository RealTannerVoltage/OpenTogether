package io.github.realtannervoltage.android.node

import android.util.Log
import com.rtm516.mcxboxbroadcast.core.Logger

object NodeLogger : Logger {
    private const val TAG = "OpenTogetherNode"

    override fun info(message: String) {
        Log.i(TAG, message)
        BroadcastNode.appendLog(message)
    }

    override fun warn(message: String) {
        Log.w(TAG, message)
        BroadcastNode.appendLog("WARN: $message")
    }

    override fun error(message: String) {
        Log.e(TAG, message)
        BroadcastNode.appendLog("ERROR: $message")
    }

    override fun error(message: String, ex: Throwable) {
        Log.e(TAG, message, ex)
        BroadcastNode.appendLog("ERROR: $message (${ex.message ?: ex.javaClass.simpleName})")
    }

    override fun debug(message: String) {
        Log.d(TAG, message)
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
