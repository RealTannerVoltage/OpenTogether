package io.github.realtannervoltage.shared.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class AppSettings(
    /** "system", "light" or "dark". Anything else counts as system. */
    val theme: String = "system",
    /**
     * The big red lever for features that work but might bite. Right now
     * it only unlocks the Minecraft version override in the Settings tab,
     * and that is already plenty of bite.
     */
    val experiments: Boolean = false,
    /**
     * Whether the first-run welcome tour has been sat through (or skipped,
     * which is the same thing as far as the app cares). False turns the
     * whole app into the OOBE screen until the tour is done once.
     */
    val oobeDone: Boolean = false,
) {
    companion object {
        const val SYSTEM = "system"
        const val LIGHT = "light"
        const val DARK = "dark"
    }
}

private val appSettingsJson = Json { ignoreUnknownKeys = true }

/**
 * App-wide settings that both tabs and the theme need to see, parked in
 * <baseDir>/app-settings.json. Hosts call [load] once before composing;
 * everything else goes through [update] which saves on every change.
 */
object AppPreferences {
    private val _settings = MutableStateFlow(AppSettings())

    val settings: StateFlow<AppSettings> = _settings

    /** Loads app-settings.json, or falls back to defaults when it's gone or garbage. */
    fun load(baseDir: File) {
        val file = File(baseDir, "app-settings.json")
        _settings.value = try {
            if (file.exists()) {
                appSettingsJson.decodeFromString<AppSettings>(file.readText())
            } else {
                AppSettings()
            }
        } catch (e: Exception) {
            AppSettings()
        }
    }

    /** Applies a change and writes it to disk immediately. */
    fun update(baseDir: File, transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        val file = File(baseDir, "app-settings.json")
        file.parentFile?.mkdirs()
        file.writeText(appSettingsJson.encodeToString(next))
    }
}
