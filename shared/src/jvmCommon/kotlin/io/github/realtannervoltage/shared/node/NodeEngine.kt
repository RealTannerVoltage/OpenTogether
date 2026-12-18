package io.github.realtannervoltage.shared.node

import com.rtm516.mcxboxbroadcast.core.SessionInfo
import com.rtm516.mcxboxbroadcast.core.SessionManager
import com.rtm516.mcxboxbroadcast.core.configs.ConfigLoader
import com.rtm516.mcxboxbroadcast.core.configs.CoreConfig
import com.rtm516.mcxboxbroadcast.core.exceptions.SessionUpdateException
import com.rtm516.mcxboxbroadcast.core.notifications.NotificationManager
import com.rtm516.mcxboxbroadcast.core.ping.PingUtil
import com.rtm516.mcxboxbroadcast.core.storage.FileStorageManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.net.InetSocketAddress
import java.net.URLEncoder
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Runs the vendored MCXboxBroadcast core in whichever app embeds this module,
 * making that device the actual broadcaster node. Mirrors the upstream
 * standalone bootstrap flow. All files live under [start]'s baseDir.
 */
object NodeEngine {
    sealed interface Status {
        data object Idle : Status
        data object Starting : Status
        data class Running(val gamertag: String?) : Status
        data class Failed(val message: String) : Status
    }

    data class DeviceCode(val verificationUri: String, val userCode: String)

    private val _status = MutableStateFlow<Status>(Status.Idle)
    val status: StateFlow<Status> = _status

    private val _deviceCode = MutableStateFlow<DeviceCode?>(null)
    val deviceCode: StateFlow<DeviceCode?> = _deviceCode

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log

    @Volatile
    private var sessionManager: SessionManager? = null

    @Volatile
    private var stopRequested = false

    @Volatile
    private var logger: com.rtm516.mcxboxbroadcast.core.Logger? = null

    private val nodeExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "opentogether-node")
    }

    fun appendLog(line: String) {
        _log.update { current -> (current + line).takeLast(300) }
    }

    internal fun postDeviceCode(code: DeviceCode?) {
        _deviceCode.value = code
    }

    fun start(baseDir: File, settings: NodeSettings, logger: com.rtm516.mcxboxbroadcast.core.Logger) {
        val current = _status.value
        if (current is Status.Starting || current is Status.Running) return
        stopRequested = false
        this.logger = logger
        _deviceCode.value = null
        _status.value = Status.Starting
        nodeExecutor.execute { runNode(baseDir, settings) }
    }

    fun stop() {
        stopRequested = true
        nodeExecutor.execute {
            shutdownManager()
            LanBroadcaster.stop()
            _status.value = Status.Idle
        }
    }

    /** The gamertag of the signed-in account, or null when there isn't one. */
    private fun currentGamertag(): String? = try {
        sessionManager?.getGamertag()
    } catch (t: Throwable) {
        null
    }

    private fun shutdownManager() {
        try {
            sessionManager?.shutdown()
        } catch (t: Throwable) {
            appendLog("Error during shutdown: ${t.message ?: t.javaClass.simpleName}")
        }
        sessionManager = null
    }

    private fun runNode(baseDir: File, settings: NodeSettings) {
        // start() always wires a logger before dispatching here; if somehow
        // not, there is nothing sane to do but walk away.
        val logger = this.logger ?: return
        try {
            val configDir = File(baseDir, "broadcaster")
            if (!configDir.exists()) configDir.mkdirs()

            // Swap the active account profile into the working cache before
            // the auth layer reads it, or it will happily sign in as whoever
            // was there last time.
            Accounts.prepareForLaunch(baseDir)

            writeConfig(File(configDir, "config.yml"), settings)

            val config = ConfigLoader.loadConfig(File(configDir, "config.yml"), "Standalone")
            if (stopRequested) return

            val storage = FileStorageManager(
                File(configDir, "cache").absolutePath,
                File(configDir, "screenshot.jpg").absolutePath,
            )
            val notificationManager = NodeNotificationManager()
            val manager = SessionManager(storage, notificationManager, logger)
            manager.setSessionConfig(config.session())

            val sessionInfo = SessionInfo(config.session().sessionInfo())
            val ip = settings.remoteAddress.trim().ifBlank { "127.0.0.1" }
            sessionInfo.setIp(ip)
            sessionInfo.setPort(settings.remotePort)
            // Experiments-gated version lies. Blank/zero means the core's
            // own codec decides, which is the right answer 99% of the time.
            sessionInfo.setVersionOverride(settings.advertisedVersion.trim().ifBlank { null })
            sessionInfo.setProtocolOverride(settings.advertisedProtocol)

            // LAN broadcast: answer discovery pings on the local network and
            // relay joins to the real server. Runs with or without a signed-in
            // account; the gamertag is looked up fresh for every pong, so it
            // shows up as the account once sign-in finishes.
            LanBroadcaster.start(ip, settings.remotePort, { currentGamertag() }, logger)

            // Fallback to the gamertag if the host name is empty (as upstream standalone does)
            if (sessionInfo.getHostName().isBlank()) {
                try {
                    val gamertag = manager.getGamertag()
                    if (!gamertag.isNullOrBlank()) sessionInfo.setHostName(gamertag)
                } catch (t: Throwable) {
                    logger.debug("Gamertag unavailable for host name fallback: ${t.message}")
                }
            }

            manager.restartCallback { restart(baseDir, settings) }

            appendLog("Signing in and creating the Xbox Live session...")
            val initialized = manager.init(sessionInfo, config.friendSync())
            if (!initialized) {
                LanBroadcaster.stop()
                _status.value = Status.Failed("Session initialization failed. See the log below.")
                return
            }
            if (stopRequested) {
                shutdownManager()
                _status.value = Status.Idle
                return
            }

            sessionManager = manager
            val gamertag = try {
                manager.getGamertag()
            } catch (t: Throwable) {
                null
            }
            // If the user signed in without a saved account, create one
            // from the gamertag so the tokens have somewhere to live.
            if (Accounts.active(baseDir) == null && !gamertag.isNullOrBlank()) {
                if (!Accounts.add(baseDir, gamertag)) {
                    // Name already taken, just activate the existing one.
                    Accounts.setActive(baseDir, Accounts.sanitize(gamertag))
                }
            }
            // The device-code dance is done and the tokens are in the working
            // cache, so park them into the active profile before anything
            // else gets a chance to mangle them.
            Accounts.saveSignedIn(baseDir)
            _status.value = Status.Running(gamertag)

            val interval = config.session().updateInterval().toLong()
            manager.scheduledThread().scheduleWithFixedDelay({
                updateSessionInfo(config, sessionInfo)
                try {
                    manager.updateSession(sessionInfo)
                    logger.debug("Updated session!")
                } catch (e: SessionUpdateException) {
                    appendLog("Failed to update session: ${e.message}")
                }
            }, interval, interval, TimeUnit.SECONDS)
        } catch (t: Throwable) {
            LanBroadcaster.stop()
            logFailure(t)
            _status.value = Status.Failed(describe(t))
        }
    }

    /**
     * "Something broke" is not a bug report. Drop the exception class, the
     * message and a stack sample into the on-screen log so a crash actually
     * says which class, library or dependency it came from.
     */
    private fun logFailure(t: Throwable) {
        var current: Throwable? = t
        var depth = 0
        while (current != null && depth < 5) {
            appendLog(if (depth == 0) {
                "Node failed: ${current.javaClass.name}: ${current.message ?: "(no message)"}"
            } else {
                "Caused by: ${current.javaClass.name}: ${current.message ?: "(no message)"}"
            })
            current.stackTrace.take(10).forEach { appendLog("    at $it") }
            current = current.cause?.takeIf { it !== current }
            depth++
        }
    }

    /** One-line summary of the deepest cause, for the status card. */
    private fun describe(t: Throwable): String {
        var cause: Throwable = t
        while (cause.cause?.let { it !== cause } == true) {
            cause = cause.cause!!
        }
        val name = cause.javaClass.simpleName.ifBlank { cause.javaClass.name }
        val message = cause.message ?: "no message"
        return "$name: $message"
    }

    private fun restart(baseDir: File, settings: NodeSettings) {
        nodeExecutor.execute {
            appendLog("Restarting session...")
            shutdownManager()
            _status.value = Status.Idle
            if (!stopRequested) {
                _status.value = Status.Starting
                runNode(baseDir, settings)
            }
        }
    }

    private fun updateSessionInfo(config: CoreConfig, sessionInfo: SessionInfo) {
        val logger = this.logger
        if (!config.session().queryServer()) return
        try {
            val address = InetSocketAddress(sessionInfo.getIp(), sessionInfo.getPort())
            val pong = PingUtil.ping(address, 1500, TimeUnit.MILLISECONDS).get()

            sessionInfo.setHostName(pong.levelName())
            sessionInfo.setWorldName(pong.serverName())
            sessionInfo.setPlayers(pong.playerCount())
            sessionInfo.setMaxPlayers(pong.maxPlayerCount())

            val gameModes = CoreConfig.SessionConfig.SessionInfo.GameMode.values()
            if (pong.gameType() >= 0 && pong.gameType() < gameModes.size) {
                sessionInfo.setGameMode(gameModes[pong.gameType()])
            }

            if (sessionInfo.getHostName().isEmpty()) {
                sessionInfo.setHostName(sessionManager?.getGamertag() ?: "OpenTogether")
            }
        } catch (e: InterruptedException) {
            if (config.session().configFallback()) {
                applyFallbackInfo(config, sessionInfo)
            } else {
                appendLog("Failed to ping server: interrupted")
            }
        } catch (e: Exception) {
            if (config.session().configFallback()) {
                logger?.debug("Failed to ping server, falling back to config values: ${e.message}")
                applyFallbackInfo(config, sessionInfo)
            } else {
                appendLog("Failed to ping server: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    private fun applyFallbackInfo(config: CoreConfig, sessionInfo: SessionInfo) {
        val info = config.session().sessionInfo()
        sessionInfo.setHostName(info.hostName())
        sessionInfo.setWorldName(info.worldName())
        sessionInfo.setPlayers(info.players())
        sessionInfo.setMaxPlayers(info.maxPlayers())
        sessionInfo.setGameMode(info.gameMode())
    }

    private fun writeConfig(configFile: File, settings: NodeSettings) {
        val mode = settings.gameMode.ifBlank { "Survival" }
        val yaml = buildString {
            appendLine("config-version: 9")
            appendLine("session:")
            appendLine("  remote-address: ${escapeYaml(settings.remoteAddress.trim())}")
            appendLine("  remote-port: ${settings.remotePort}")
            appendLine("  session-info:")
            appendLine("    host-name: ${escapeYaml(settings.hostName)}")
            appendLine("    world-name: ${escapeYaml(settings.worldName)}")
            appendLine("    game-mode: $mode")
            appendLine("    players: 0")
            appendLine("    max-players: ${settings.maxPlayers}")
            appendLine("friend-sync:")
            appendLine("  auto-friend: true")
            appendLine("  initial-invite: true")
        }
        configFile.writeText(yaml)
    }

    private fun escapeYaml(value: String): String {
        val safe = value.replace("\\", "\\\\").replace("\"", "\\\"")
        return "\"$safe\""
    }
}

/**
 * Surfaces the device-code sign-in prompt to the app UI instead of a
 * system notification, and logs friend restriction notices.
 */
class NodeNotificationManager : NotificationManager {
    override fun sendSessionExpiredNotification(verificationUri: String, userCode: String) {
        NodeEngine.appendLog("Sign-in required: open $verificationUri and enter code $userCode")
        NodeEngine.postDeviceCode(NodeEngine.DeviceCode(verificationUri, userCode))
    }

    override fun sendFriendRestrictionNotification(username: String, xuid: String) {
        NodeEngine.appendLog("$username ($xuid) has restrictions that prevent them from becoming friends with this account.")
    }
}

/**
 * The Microsoft sign-in page with the device code prefilled. The parameter
 * is otc, not code: code gets quietly ignored by the page. The code rides
 * through URL encoding untouched, so what the sign-in card showed is what
 * lands in the browser.
 */
fun microsoftDeviceSignInUrl(userCode: String): String =
    "https://www.microsoft.com/link?otc=" + URLEncoder.encode(userCode, Charsets.UTF_8)
