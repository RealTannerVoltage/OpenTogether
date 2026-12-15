package io.github.realtannervoltage.shared.node

import com.google.gson.JsonParser
import java.io.File

/**
 * Saved Microsoft accounts, one JSON blob each under
 * <baseDir>/broadcaster/accounts/<name>.json. The blobs are the same
 * cache.json the auth layer writes, so a profile is just a parked cache:
 * pick one as active and the engine swaps it into cache.json before
 * signing in, then copies the fresh tokens back afterwards.
 */
object Accounts {
    private fun dir(baseDir: File): File = File(File(baseDir, "broadcaster"), "accounts")

    private fun cacheFile(baseDir: File): File = File(File(baseDir, "broadcaster"), "cache/cache.json")

    private fun activeFile(baseDir: File): File = File(dir(baseDir), "_active.txt")

    /** Every saved account name, sorted. The _active marker file never shows up here. */
    fun list(baseDir: File): List<String> {
        val folder = dir(baseDir)
        if (!folder.exists()) return emptyList()
        return folder.listFiles { file -> file.isFile && file.extension == "json" }
            ?.map { it.nameWithoutExtension }
            ?.sorted()
            ?: emptyList()
    }

    /** The active account name, or null when none is picked. */
    fun active(baseDir: File): String? {
        val file = activeFile(baseDir)
        if (!file.exists()) return null
        val name = file.readText().trim()
        return name.ifBlank { null }
    }

    fun setActive(baseDir: File, name: String?) {
        val marker = activeFile(baseDir)
        if (name == null) {
            marker.delete()
        } else {
            marker.parentFile.mkdirs()
            marker.writeText(name)
        }
    }

    /** True when a profile is parked with real auth tokens in it. */
    fun hasTokens(baseDir: File, name: String): Boolean {
        val file = File(dir(baseDir), "$name.json")
        if (!file.exists()) return false
        return try {
            JsonParser.parseString(file.readText()).isJsonObject
        } catch (t: Throwable) {
            false
        }
    }

    /**
     * Adds a brand new account with the given label and makes it active.
     * Its profile starts empty, so the next broadcast start runs the
     * device-code sign-in dance and the tokens land in this profile.
     * Returns false when the name is unusable or already taken.
     */
    fun add(baseDir: File, name: String): Boolean {
        val clean = sanitize(name)
        if (clean.isBlank()) return false
        val folder = dir(baseDir)
        folder.mkdirs()
        val file = File(folder, "$clean.json")
        if (file.exists()) return false
        file.writeText("")
        setActive(baseDir, clean)
        return true
    }

    /**
     * Deletes an account profile. If it was active, the active marker goes
     * too and the working cache is dropped, so nothing signs in as a ghost.
     */
    fun delete(baseDir: File, name: String) {
        File(dir(baseDir), "$name.json").delete()
        if (active(baseDir) == name) {
            setActive(baseDir, null)
            cacheFile(baseDir).delete()
        }
    }

    /**
     * Best-effort gamertag scraped out of a parked profile's auth JSON.
     * The schema is the auth library's business, so this just digs for a
     * "Gamertag" key wherever it hides and shrugs when there isn't one.
     */
    fun gamertagOf(baseDir: File, name: String): String? {
        val file = File(dir(baseDir), "$name.json")
        if (!file.exists()) return null
        return try {
            findGamertag(JsonParser.parseString(file.readText()))
        } catch (t: Throwable) {
            null
        }
    }

    private fun findGamertag(element: com.google.gson.JsonElement?): String? {
        if (element == null || element.isJsonNull) return null
        if (element.isJsonObject) {
            for ((key, value) in element.asJsonObject.entrySet()) {
                if (key.equals("Gamertag", ignoreCase = true) && value.isJsonPrimitive) {
                    return value.asJsonPrimitive.asString.ifBlank { null }
                }
            }
            for ((_, value) in element.asJsonObject.entrySet()) {
                findGamertag(value)?.let { return it }
            }
        } else if (element.isJsonArray) {
            for (item in element.asJsonArray) {
                findGamertag(item)?.let { return it }
            }
        }
        return null
    }

    /**
     * Runs right before the engine signs in: put the active profile's
     * tokens into the working cache. An empty profile clears the cache so
     * the auth layer asks for a fresh device code instead of resurrecting
     * whoever signed in last.
     */
    fun prepareForLaunch(baseDir: File) {
        val name = active(baseDir) ?: return
        val profile = File(dir(baseDir), "$name.json")
        val cache = cacheFile(baseDir)
        if (!profile.exists() || profile.readText().isBlank()) {
            cache.delete()
        } else {
            cache.parentFile.mkdirs()
            profile.copyTo(cache, overwrite = true)
        }
    }

    /** Park the freshly signed-in tokens back into the active profile. */
    fun saveSignedIn(baseDir: File) {
        val name = active(baseDir) ?: return
        val cache = cacheFile(baseDir)
        if (!cache.exists()) return
        val profile = File(dir(baseDir), "$name.json")
        profile.parentFile.mkdirs()
        cache.copyTo(profile, overwrite = true)
    }

    /**
     * Account names become file names, so keep them tame. Letters, digits,
     * spaces, dashes and underscores; everything else becomes a dash.
     */
    fun sanitize(name: String): String {
        return name.trim()
            .replace(Regex("[^A-Za-z0-9 _-]"), "-")
            .trim()
            .take(32)
    }
}
