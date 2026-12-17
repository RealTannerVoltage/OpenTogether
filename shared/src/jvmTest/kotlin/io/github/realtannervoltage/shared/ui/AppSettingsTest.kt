package io.github.realtannervoltage.shared.ui

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppSettingsTest {
    /**
     * Settings files written before the OOBE existed have no oobeDone in
     * them. Those users should get the tour exactly once, not a crash.
     */
    @Test
    fun `settings files from before the oobe flag still load`() {
        val settings = Json { ignoreUnknownKeys = true }
            .decodeFromString<AppSettings>("{\"theme\":\"dark\"}")
        assertEquals("dark", settings.theme)
        assertFalse(settings.oobeDone)
    }
}
