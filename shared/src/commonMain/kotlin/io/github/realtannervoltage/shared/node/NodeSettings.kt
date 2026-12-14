package io.github.realtannervoltage.shared.node

import kotlinx.serialization.Serializable

@Serializable
data class NodeSettings(
    val remoteAddress: String = "",
    val remotePort: Int = 19132,
    val hostName: String = "OpenTogether",
    val worldName: String = "Minecraft Server",
    val gameMode: String = "Survival",
    val maxPlayers: Int = 20,
) {
    /**
     * Returns a human-readable complaint about the settings, or null if
     * they're good to go.
     */
    fun validate(): String? {
        val modes = listOf("Survival", "Creative", "Adventure")
        if (remoteAddress.isBlank() || remoteAddress.any(Char::isWhitespace)) {
            return "Server address is required."
        }
        if (remotePort !in 1..65535) {
            return "Server port must be between 1 and 65535."
        }
        if (hostName.isBlank() || hostName.length > 64) {
            return "Broadcast name must be 1-64 characters."
        }
        if (worldName.isBlank() || worldName.length > 64) {
            return "World name must be 1-64 characters."
        }
        if (gameMode !in modes) {
            return "Game mode must be Survival, Creative, or Adventure."
        }
        if (maxPlayers !in 1..100) {
            return "Maximum players must be between 1 and 100."
        }
        return null
    }
}
