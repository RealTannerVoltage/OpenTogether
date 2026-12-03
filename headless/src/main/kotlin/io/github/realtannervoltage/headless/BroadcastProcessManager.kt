package io.github.realtannervoltage.headless

import io.github.realtannervoltage.shared.BroadcastConfig
import io.github.realtannervoltage.shared.BroadcastStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.TimeUnit

interface BroadcastController {
    fun status(): BroadcastStatus
    fun config(): BroadcastConfig?
    fun saveConfig(config: BroadcastConfig)
    fun start(): BroadcastStatus
    fun stop(): BroadcastStatus
}

class BroadcastProcessManager(
    private val jarPath: Path,
    private val dataDirectory: Path,
) : BroadcastController {
    private val configPath = dataDirectory.resolve("opentogether-config.json")
    private val logPath = dataDirectory.resolve("mcxboxbroadcast.log")
    private var process: Process? = null
    private var config: BroadcastConfig? = loadSavedConfig()

    @Synchronized
    override fun status(): BroadcastStatus {
        val runningProcess = process
        return if (runningProcess?.isAlive == true) {
            BroadcastStatus(true, runningProcess.pid(), "MCXboxBroadcast is running.")
        } else {
            BroadcastStatus(false, message = if (config == null) {
                "No broadcast configuration has been saved."
            } else {
                "MCXboxBroadcast is stopped."
            })
        }
    }

    @Synchronized
    override fun config(): BroadcastConfig? = config

    @Synchronized
    override fun saveConfig(config: BroadcastConfig) {
        config.validate()
        check(process?.isAlive != true) { "Stop the broadcaster before changing its configuration." }
        Files.createDirectories(dataDirectory)
        Files.writeString(
            configPath,
            Json.encodeToString(config),
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE,
        )
        writeUpstreamConfig(config)
        this.config = config
    }

    @Synchronized
    override fun start(): BroadcastStatus {
        if (process?.isAlive == true) {
            return status()
        }
        val savedConfig = config ?: throw IllegalStateException("Save a broadcast configuration before starting.")
        savedConfig.validate()
        check(Files.isRegularFile(jarPath)) {
            "MCXboxBroadcast standalone JAR was not found at $jarPath."
        }
        Files.createDirectories(dataDirectory)
        writeUpstreamConfig(savedConfig)

        val javaExecutable = Path.of(
            System.getProperty("java.home"),
            "bin",
            if (System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) "java.exe" else "java",
        )
        check(Files.isRegularFile(javaExecutable)) {
            "Java executable was not found at $javaExecutable."
        }
        process = ProcessBuilder(
            javaExecutable.toString(),
            "-jar",
            jarPath.toAbsolutePath().toString(),
        )
            .directory(dataDirectory.toFile())
            .redirectErrorStream(true)
            .redirectOutput(ProcessBuilder.Redirect.appendTo(logPath.toFile()))
            .start()

        val started = process ?: throw IllegalStateException("Broadcaster process failed to start.")
        if (!started.isAlive) {
            throw IOException("MCXboxBroadcast exited during startup; inspect $logPath.")
        }
        return status()
    }

    @Synchronized
    override fun stop(): BroadcastStatus {
        val runningProcess = process
        if (runningProcess?.isAlive != true) {
            return status()
        }

        runningProcess.destroy()
        try {
            if (!runningProcess.waitFor(15, TimeUnit.SECONDS)) {
                runningProcess.destroyForcibly()
                if (!runningProcess.waitFor(5, TimeUnit.SECONDS)) {
                    throw IOException("MCXboxBroadcast did not stop after a forced shutdown.")
                }
            }
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Interrupted while stopping MCXboxBroadcast.", exception)
        }
        return status()
    }

    private fun loadSavedConfig(): BroadcastConfig? {
        if (!Files.exists(configPath)) return null
        return Json.decodeFromString(Files.readString(configPath))
    }

    private fun writeUpstreamConfig(config: BroadcastConfig) {
        val yaml = """
            config-version: 9
            session:
              remote-address: ${yamlString(config.remoteAddress)}
              remote-port: "${config.remotePort}"
              query-server: false
              session-info:
                host-name: ${yamlString(config.hostName)}
                world-name: ${yamlString(config.worldName)}
                game-mode: ${config.gameMode}
                players: 0
                max-players: ${config.maxPlayers}
        """.trimIndent() + "\n"
        Files.writeString(
            dataDirectory.resolve("config.yml"),
            yaml,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE,
        )
    }

    private fun yamlString(value: String): String =
        "\"${value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r")}\""
}
