package io.github.realtannervoltage.android.node

import android.content.Context
import org.json.JSONObject

data class NodeSettings(
    val remoteAddress: String = "",
    val remotePort: Int = 19132,
    val hostName: String = "OpenTogether",
    val worldName: String = "Minecraft Server",
    val gameMode: String = "Survival",
    val maxPlayers: Int = 20,
)

private const val PREFS = "opentogether_node"
private const val KEY_SETTINGS = "settings_json"

fun loadNodeSettings(context: Context): NodeSettings {
    val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SETTINGS, null) ?: return NodeSettings()
    return try {
        val obj = JSONObject(json)
        NodeSettings(
            remoteAddress = obj.optString("remoteAddress", ""),
            remotePort = obj.optInt("remotePort", 19132),
            hostName = obj.optString("hostName", "OpenTogether"),
            worldName = obj.optString("worldName", "Minecraft Server"),
            gameMode = obj.optString("gameMode", "Survival"),
            maxPlayers = obj.optInt("maxPlayers", 20),
        )
    } catch (e: Exception) {
        NodeSettings()
    }
}

fun saveNodeSettings(context: Context, settings: NodeSettings) {
    val obj = JSONObject()
        .put("remoteAddress", settings.remoteAddress)
        .put("remotePort", settings.remotePort)
        .put("hostName", settings.hostName)
        .put("worldName", settings.worldName)
        .put("gameMode", settings.gameMode)
        .put("maxPlayers", settings.maxPlayers)
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit().putString(KEY_SETTINGS, obj.toString()).apply()
}
