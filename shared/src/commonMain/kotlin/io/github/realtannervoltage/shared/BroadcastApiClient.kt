package io.github.realtannervoltage.shared

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val responseJson = Json { ignoreUnknownKeys = true }

class BroadcastApiClient(
    baseUrl: String,
    private val bearerToken: String,
    private val transport: ApiTransport = createApiTransport(),
) {
    private val baseUrl = baseUrl.trim().trimEnd('/')

    init {
        require(this.baseUrl.startsWith("http://") || this.baseUrl.startsWith("https://")) {
            "Host URL must start with http:// or https://."
        }
        require(bearerToken.isNotBlank()) { "Control token is required." }
    }

    suspend fun status(): BroadcastStatus =
        request("GET", "/api/v1/status", null)

    suspend fun config(): BroadcastConfig? =
        request<BroadcastConfigResponse>("GET", "/api/v1/config", null).config

    suspend fun saveConfig(config: BroadcastConfig) {
        config.validate()
        request<BroadcastStatus>("PUT", "/api/v1/config", Json.encodeToString(config))
    }

    suspend fun start(): BroadcastStatus =
        request("POST", "/api/v1/broadcast/start", "{}")

    suspend fun stop(): BroadcastStatus =
        request("POST", "/api/v1/broadcast/stop", "{}")

    private suspend inline fun <reified T> request(
        method: String,
        path: String,
        body: String?,
    ): T {
        val response = transport.execute("$baseUrl$path", method, bearerToken, body)
        return responseJson.decodeFromString(response)
    }
}
