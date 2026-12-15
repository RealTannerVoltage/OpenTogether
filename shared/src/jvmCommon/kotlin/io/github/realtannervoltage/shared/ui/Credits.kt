package io.github.realtannervoltage.shared.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * One name in the credits card. [contributions] only shows up when the
 * list came from GitHub, the built-in fallback doesn't pretend to know.
 */
@Serializable
data class Credit(
    val login: String,
    val url: String? = null,
    val contributions: Int? = null,
)

@Serializable
private data class ContributorDto(
    val login: String,
    @SerialName("html_url") val htmlUrl: String,
    val contributions: Int,
)

@Serializable
private data class CreditsCache(
    val fetchedAtMillis: Long,
    val credits: List<Credit>,
)

/**
 * Credits for the About screen. Pulls the contributor list from the GitHub
 * API, keeps it in a cache file so the app doesn't hammer (or depend on)
 * the network, and falls back to the built-in crew when GitHub is nowhere
 * to be found.
 */
object Credits {
    private const val contributorsUrl =
        "https://api.github.com/repos/RealTannerVoltage/OpenTogether/contributors"

    private const val cacheFileName = "credits-cache.json"
    private const val cacheTtlMillis = 24 * 60 * 60 * 1000L

    /** Shown when the network is down and the cache is empty. */
    private val hardcodedDefaults = listOf(
        Credit("RealTannerVoltage", "https://github.com/RealTannerVoltage"),
        Credit("Mistral Vibe", "https://github.com/apps/mistral-vibe"),
    )

    /**
     * The built-in crew, generated at build time by the updateBuiltinCredits
     * gradle task (see BuiltinCredits.kt). Empty only if that task somehow
     * never ran, in which case the hardcoded two carry the flag.
     */
    val defaults: List<Credit> get() = builtinCredits.ifEmpty { hardcodedDefaults }

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Fresh cache wins without touching the network. Stale cache plus a
     * reachable GitHub means a refresh; GitHub unreachable means the stale
     * cache is better than nothing, and empty everything means defaults.
     */
    suspend fun load(baseDir: File): List<Credit> = withContext(Dispatchers.IO) {
        val cacheFile = File(baseDir, cacheFileName)
        val cached = readCache(cacheFile)
        if (cached != null && System.currentTimeMillis() - cached.fetchedAtMillis < cacheTtlMillis) {
            return@withContext cached.credits
        }
        try {
            val fresh = fetchContributors()
            if (fresh.isEmpty()) throw IllegalStateException("GitHub returned no contributors")
            writeCache(cacheFile, fresh)
            fresh
        } catch (t: Throwable) {
            cached?.credits ?: defaults
        }
    }

    /** A shoutout, not a phonebook. */
    private fun fetchContributors(): List<Credit> {
        val connection = URL(contributorsUrl).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "OpenTogether")
            if (connection.responseCode != 200) {
                throw IllegalStateException("GitHub said HTTP ${connection.responseCode}")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val contributors = json.decodeFromString<List<ContributorDto>>(body)
            return contributors
                .sortedByDescending { it.contributions }
                .take(12)
                .map { Credit(it.login, it.htmlUrl, it.contributions) }
        } finally {
            connection.disconnect()
        }
    }

    private fun readCache(cacheFile: File): CreditsCache? {
        if (!cacheFile.isFile) return null
        return try {
            json.decodeFromString<CreditsCache>(cacheFile.readText())
        } catch (t: Throwable) {
            null
        }
    }

    private fun writeCache(cacheFile: File, credits: List<Credit>) {
        try {
            val payload = json.encodeToString(
                CreditsCache(System.currentTimeMillis(), credits),
            )
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(payload)
        } catch (t: Throwable) {
            // a lost cache just means the next open tries the network again
        }
    }
}
