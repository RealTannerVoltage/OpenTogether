package io.github.realtannervoltage.headless

import io.github.realtannervoltage.shared.ApiErrorResponse
import io.github.realtannervoltage.shared.BroadcastConfig
import io.github.realtannervoltage.shared.BroadcastConfigResponse
import io.github.realtannervoltage.shared.BroadcastStatus
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.Executors

class ControlServer(
    bindAddress: InetAddress,
    port: Int,
    private val bearerToken: String,
    private val controller: BroadcastController,
) : AutoCloseable {
    private val server: HttpServer
    private val executor = Executors.newFixedThreadPool(4)

    val port: Int
        get() = server.address.port

    init {
        require(bindAddress.isLoopbackAddress) {
            "The control API must bind to loopback; expose it remotely through an HTTPS reverse proxy."
        }
        require(bearerToken.length >= 32) { "Control token must contain at least 32 characters." }
        server = HttpServer.create(InetSocketAddress(bindAddress, port), 0)
        server.executor = executor
        server.createContext("/") { exchange -> handle(exchange) }
    }

    fun start() = server.start()

    override fun close() {
        server.stop(1)
        executor.shutdown()
    }

    private fun handle(exchange: HttpExchange) {
        exchange.use {
            try {
                if (exchange.requestURI.path == "/health" && exchange.requestMethod == "GET") {
                    respond(exchange, 200, """{"ok":true}""")
                    return
                }
                if (exchange.requestURI.path.startsWith("/api/v1/") && !authorized(exchange)) {
                    respond(exchange, 401, Json.encodeToString(ApiErrorResponse("Unauthorized.")))
                    return
                }

                when (exchange.requestURI.path) {
                    "/api/v1/status" -> {
                        if (exchange.requestMethod != "GET") {
                            respond(exchange, 405, Json.encodeToString(ApiErrorResponse("Method not allowed.")))
                        } else {
                            respond(exchange, 200, Json.encodeToString(controller.status()))
                        }
                    }
                    "/api/v1/config" -> {
                        when (exchange.requestMethod) {
                            "GET" -> respond(
                                exchange,
                                200,
                                Json.encodeToString(BroadcastConfigResponse(controller.config())),
                            )
                            "PUT" -> {
                                val config = Json.decodeFromString<BroadcastConfig>(readBody(exchange))
                                config.validate()
                                controller.saveConfig(config)
                                respond(exchange, 200, Json.encodeToString(controller.status()))
                            }
                            else -> respond(exchange, 405, Json.encodeToString(ApiErrorResponse("Method not allowed.")))
                        }
                    }
                    "/api/v1/broadcast/start" -> action(exchange, "POST", controller::start)
                    "/api/v1/broadcast/stop" -> action(exchange, "POST", controller::stop)
                    else -> respond(exchange, 404, Json.encodeToString(ApiErrorResponse("Not found.")))
                }
            } catch (exception: IllegalArgumentException) {
                respond(exchange, 400, Json.encodeToString(ApiErrorResponse(exception.message ?: "Invalid request.")))
            } catch (exception: IllegalStateException) {
                respond(exchange, 409, Json.encodeToString(ApiErrorResponse(exception.message ?: "Operation conflict.")))
            } catch (exception: Exception) {
                System.err.println("Control API request failed: ${exception.message}")
                respond(exchange, 500, Json.encodeToString(ApiErrorResponse("Operation failed; inspect the daemon log.")))
            }
        }
    }

    private fun action(exchange: HttpExchange, method: String, operation: () -> BroadcastStatus) {
        if (exchange.requestMethod != method) {
            respond(exchange, 405, Json.encodeToString(ApiErrorResponse("Method not allowed.")))
            return
        }
        respond(exchange, 200, Json.encodeToString(operation()))
    }

    private fun authorized(exchange: HttpExchange): Boolean {
        val authorization = exchange.requestHeaders.getFirst("Authorization") ?: return false
        if (!authorization.startsWith("Bearer ")) return false
        val suppliedToken = authorization.removePrefix("Bearer ")
        return MessageDigest.isEqual(
            bearerToken.toByteArray(StandardCharsets.UTF_8),
            suppliedToken.toByteArray(StandardCharsets.UTF_8),
        )
    }

    private fun readBody(exchange: HttpExchange): String {
        val bytes = exchange.requestBody.use { it.readNBytes(MAX_BODY_BYTES + 1) }
        if (bytes.size > MAX_BODY_BYTES) {
            throw IllegalArgumentException("Request body exceeds $MAX_BODY_BYTES bytes.")
        }
        return bytes.toString(StandardCharsets.UTF_8)
    }

    private fun respond(exchange: HttpExchange, statusCode: Int, body: String) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        exchange.responseHeaders.set("Content-Type", "application/json; charset=utf-8")
        exchange.responseHeaders.set("Cache-Control", "no-store")
        try {
            exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        } catch (exception: IOException) {
            System.err.println("Failed to send control API response: ${exception.message}")
        }
    }

    companion object {
        private const val MAX_BODY_BYTES = 64 * 1024
    }
}
