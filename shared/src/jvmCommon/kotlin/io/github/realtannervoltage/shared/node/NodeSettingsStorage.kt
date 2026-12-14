package io.github.realtannervoltage.shared.node

import kotlinx.serialization.json.Json
import java.io.File

private val json = Json { ignoreUnknownKeys = true }

/** Loads the node settings from <baseDir>/settings.json, or defaults. */
fun loadNodeSettings(baseDir: File): NodeSettings {
    val file = File(baseDir, "settings.json")
    if (!file.exists()) return NodeSettings()
    return try {
        json.decodeFromString<NodeSettings>(file.readText())
    } catch (e: Exception) {
        NodeSettings()
    }
}

/** Saves the node settings to <baseDir>/settings.json. */
fun saveNodeSettings(baseDir: File, settings: NodeSettings) {
    val file = File(baseDir, "settings.json")
    if (!baseDir.exists()) baseDir.mkdirs()
    file.writeText(json.encodeToString(NodeSettings.serializer(), settings))
}
