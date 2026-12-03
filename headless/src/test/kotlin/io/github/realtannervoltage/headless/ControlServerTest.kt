package io.github.realtannervoltage.headless

import io.github.realtannervoltage.shared.BroadcastConfig
import io.github.realtannervoltage.shared.BroadcastStatus
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI

class ControlServerTest {
    private val token = "test-control-token-that-is-at-least-32-chars"
    private lateinit var controller: FakeController
    private lateinit var server: ControlServer

    @Before
    fun startServer() {
        controller = FakeController()
        server = ControlServer(InetAddress.getLoopbackAddress(), 0, token, controller)
        server.start()
    }

    @After
    fun stopServer() {
        server.close()
    }

    @Test
    fun rejectsRequestsWithoutBearerToken() {
        val response = request("/api/v1/status", "GET")

        assertEquals(401, response.first)
        assertTrue(response.second.contains("Unauthorized"))
    }

    @Test
    fun savesValidatedConfigForAuthenticatedRequest() {
        val config = BroadcastConfig(
            remoteAddress = "bedrock.example.net",
            remotePort = 19132,
            hostName = "OpenTogether",
            worldName = "Survival",
        )
        val response = request(
            path = "/api/v1/config",
            method = "PUT",
            body = Json.encodeToString(BroadcastConfig.serializer(), config),
            token = token,
        )

        assertEquals(200, response.first)
        assertEquals(config, controller.savedConfig)

        val saved = request("/api/v1/config", "GET", token = token)
        assertEquals(200, saved.first)
        assertTrue(saved.second.contains("bedrock.example.net"))
    }

    @Test
    fun rejectsInvalidConfigurationWithoutSavingIt() {
        val config = BroadcastConfig(
            remoteAddress = "bedrock.example.net",
            remotePort = 70000,
            hostName = "OpenTogether",
            worldName = "Survival",
        )
        val response = request(
            path = "/api/v1/config",
            method = "PUT",
            body = Json.encodeToString(BroadcastConfig.serializer(), config),
            token = token,
        )

        assertEquals(400, response.first)
        assertEquals(null, controller.savedConfig)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonLoopbackBindAddresses() {
        ControlServer(InetAddress.getByName("0.0.0.0"), 0, token, controller)
    }

    private fun request(
        path: String,
        method: String,
        body: String? = null,
        token: String? = null,
    ): Pair<Int, String> {
        val connection = URI("http://127.0.0.1:${server.port}$path").toURL()
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.bufferedWriter().use { it.write(body) }
            }
            val statusCode = connection.responseCode
            val response = (if (statusCode < 400) connection.inputStream else connection.errorStream)
                .bufferedReader()
                .use { it.readText() }
            return statusCode to response
        } finally {
            connection.disconnect()
        }
    }

    private class FakeController : BroadcastController {
        var savedConfig: BroadcastConfig? = null

        override fun status() = BroadcastStatus(false, message = "Stopped.")

        override fun config() = savedConfig

        override fun saveConfig(config: BroadcastConfig) {
            savedConfig = config
        }

        override fun start() = BroadcastStatus(true, 42, "Running.")

        override fun stop() = BroadcastStatus(false, message = "Stopped.")
    }
}
