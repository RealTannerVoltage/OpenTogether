// The stuff both apps are made of: the broadcaster node engine, the node
// settings, and the Compose screen that drives them. The Android and desktop
// apps are just shells around this.

import java.net.HttpURLConnection
import java.net.URL

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "io.github.realtannervoltage.shared"
        compileSdk = 37
        minSdk = 28
    }

    jvm()

    sourceSets {
        // The node engine and the shared screen use java.io.File and the
        // vendored broadcaster core, which both JVM targets can eat. So they
        // live in this intermediate source set instead of commonMain.
        val jvmCommon by creating {
            dependsOn(commonMain.get())
        }
        androidMain.get().dependsOn(jvmCommon)
        jvmMain.get().dependsOn(jvmCommon)

        commonMain.dependencies {
            val composeVersion = libs.versions.compose.get()
            val material3Version = libs.versions.material3.get()
            // api so the Android and desktop apps can build on the shared UI.
            api("org.jetbrains.compose.runtime:runtime:$composeVersion")
            api("org.jetbrains.compose.foundation:foundation:$composeVersion")
            api("org.jetbrains.compose.material3:material3:$material3Version")
            // the whole icon shelf, because drawing glyphs on a canvas by
            // hand was getting embarrassing
            api(libs.material.icons.extended)
            api("org.jetbrains.compose.ui:ui:$composeVersion")
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.serialization.json)
        }
        jvmCommon.dependencies {
            api(project(":broadcaster"))
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
        }
        jvmTest.dependencies {
            implementation(libs.junit)
        }
    }
}

/**
 * Rewrites BuiltinCredits.kt from the GitHub contributor list so every
 * build ships a fresh built-in fallback for the About screen. No network,
 * or GitHub sulking? The existing file stays, and if there is no file yet
 * the hardcoded two-name crew gets written instead.
 */
val builtinCreditsFile = file("src/jvmCommon/kotlin/io/github/realtannervoltage/shared/ui/BuiltinCredits.kt")

val updateBuiltinCredits by tasks.registering {
    group = "build"
    description = "Refreshes the built-in credits fallback from the GitHub contributor list"
    outputs.file(builtinCreditsFile)
    // locals on task scope, not script scope, or the configuration cache
    // files a complaint about script object references
    val outFile = builtinCreditsFile
    doLast {
        data class Entry(val login: String, val url: String, val contributions: Int)

        val entries = mutableListOf<Entry>()
        var fetched = false
        try {
            val connection = URL("https://api.github.com/repos/RealTannerVoltage/OpenTogether/contributors")
                .openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "OpenTogether-gradle")
                if (connection.responseCode != 200) {
                    throw IllegalStateException("HTTP ${connection.responseCode}")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val parsed = groovy.json.JsonSlurper().parseText(body) as List<*>
                parsed.filterIsInstance<Map<*, *>>().forEach { raw ->
                    val login = raw["login"] as? String ?: return@forEach
                    val url = raw["html_url"] as? String ?: ""
                    val contributions = (raw["contributions"] as? Number)?.toInt() ?: 0
                    entries.add(Entry(login, url, contributions))
                }
                if (entries.isEmpty()) throw IllegalStateException("GitHub returned no contributors")
                fetched = true
            } finally {
                connection.disconnect()
            }
        } catch (t: Throwable) {
            println("updateBuiltinCredits: GitHub unreachable, keeping the current built-in credits")
        }

        if (!fetched && !outFile.exists()) {
            // never generated before and no network: ship the core crew at least
            entries.add(Entry("RealTannerVoltage", "https://github.com/RealTannerVoltage", 0))
            entries.add(Entry("Mistral Vibe", "https://github.com/apps/mistral-vibe", 0))
        }
        if (entries.isEmpty()) return@doLast

        fun escape(value: String) = value.replace("\\", "\\\\").replace("\"", "\\\"")

        val lines = entries
            .sortedByDescending { it.contributions }
            .take(12)
            .joinToString("\n") { entry ->
                "    Credit(\"${escape(entry.login)}\", \"${escape(entry.url)}\", ${entry.contributions}),"
            }
        val content = """
            |package io.github.realtannervoltage.shared.ui
            |
            |// Generated by the updateBuiltinCredits gradle task, the CI keeps this
            |// fresh. Hand-editing it just means the next build un-edits it.
            |internal val builtinCredits = listOf(
            |$lines
            |)
        """.trimMargin() + "\n"

        if (outFile.exists() && outFile.readText() == content) {
            return@doLast
        }
        outFile.parentFile.mkdirs()
        outFile.writeText(content)
    }
}
