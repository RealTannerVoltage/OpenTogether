package io.github.realtannervoltage.headless

import java.net.InetAddress
import java.nio.file.Path

fun main(args: Array<String>) {
    val options = parseArguments(args)
    val token = System.getenv("OPENTOGETHER_CONTROL_TOKEN")
        ?: error("Set OPENTOGETHER_CONTROL_TOKEN to a secret of at least 32 characters.")
    val jarPath = options["jar"]?.let(Path::of)
        ?: System.getenv("MCXBOX_BROADCAST_JAR")?.let(Path::of)
        ?: error("Pass --jar /path/to/MCXboxBroadcastStandalone.jar or set MCXBOX_BROADCAST_JAR.")
    val bindAddress = InetAddress.getByName(options["bind"] ?: "127.0.0.1")
    require(bindAddress.isLoopbackAddress) {
        "The control daemon only binds to loopback; configure an HTTPS reverse proxy for remote access."
    }
    val port = options["port"]?.toIntOrNull() ?: 8765
    require(port in 1..65535) { "Port must be between 1 and 65535." }
    val dataDirectory = Path.of(options["data-dir"] ?: "opentogether-data").toAbsolutePath()
    val controller = BroadcastProcessManager(jarPath.toAbsolutePath(), dataDirectory)
    val server = ControlServer(bindAddress, port, token, controller)

    Runtime.getRuntime().addShutdownHook(Thread {
        try {
            controller.stop()
        } catch (exception: Exception) {
            System.err.println("Failed to stop MCXboxBroadcast during shutdown: ${exception.message}")
        }
        server.close()
    })
    server.start()
    println("OpenTogether control API listening on http://${bindAddress.hostAddress}:$port")
    println("Remote access must use an HTTPS reverse proxy to this loopback address.")
    println("MCXboxBroadcast logs: ${dataDirectory.resolve("mcxboxbroadcast.log")}")
}

private fun parseArguments(args: Array<String>): Map<String, String> {
    val options = mutableMapOf<String, String>()
    var index = 0
    while (index < args.size) {
        val key = args[index]
        require(key in setOf("--jar", "--bind", "--port", "--data-dir")) {
            "Unknown option: $key"
        }
        require(index + 1 < args.size && !args[index + 1].startsWith("--")) {
            "Missing value for $key."
        }
        options[key.removePrefix("--")] = args[index + 1]
        index += 2
    }
    return options
}
