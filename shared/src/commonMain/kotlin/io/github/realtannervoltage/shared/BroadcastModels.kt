package io.github.realtannervoltage.shared

import kotlinx.serialization.Serializable

@Serializable
data class BroadcastConfig(
    val remoteAddress: String,
    val remotePort: Int,
    val hostName: String,
    val worldName: String,
    val gameMode: String = "Survival",
    val maxPlayers: Int = 20,
) {
    fun validate() {
        require(remoteAddress.isNotBlank()) { "Server address is required." }
        require(remoteAddress.length <= 253 && !remoteAddress.any(Char::isWhitespace)) {
            "Server address must be a hostname or IP address."
        }
        require(remotePort in 1..65535) { "Server port must be between 1 and 65535." }
        require(hostName.isNotBlank() && hostName.length <= 64 && hostName.none(Char::isISOControl)) {
            "Broadcast name must be between 1 and 64 characters."
        }
        require(worldName.isNotBlank() && worldName.length <= 64 && worldName.none(Char::isISOControl)) {
            "World name must be between 1 and 64 characters."
        }
        require(gameMode in setOf("Survival", "Creative", "Adventure")) {
            "Game mode must be Survival, Creative, or Adventure."
        }
        require(maxPlayers in 1..100) { "Maximum players must be between 1 and 100." }
    }
}

@Serializable
data class BroadcastStatus(
    val running: Boolean,
    val processId: Long? = null,
    val message: String,
)

@Serializable
data class BroadcastConfigResponse(val config: BroadcastConfig?)

@Serializable
data class ApiErrorResponse(val error: String)
