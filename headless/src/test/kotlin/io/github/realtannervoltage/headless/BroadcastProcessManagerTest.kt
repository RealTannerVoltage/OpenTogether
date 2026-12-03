package io.github.realtannervoltage.headless

import io.github.realtannervoltage.shared.BroadcastConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.Files

class BroadcastProcessManagerTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun savesConfigAndWritesQuotedUpstreamYaml() {
        val dataDirectory = temporaryFolder.root.toPath().resolve("data")
        val config = BroadcastConfig(
            remoteAddress = "bedrock.example.net",
            remotePort = 19132,
            hostName = "Build \"A\"",
            worldName = "Survival world",
            gameMode = "Creative",
            maxPlayers = 12,
        )

        val manager = BroadcastProcessManager(temporaryFolder.root.toPath().resolve("broadcaster.jar"), dataDirectory)
        manager.saveConfig(config)

        assertEquals(config, manager.config())
        val yaml = Files.readString(dataDirectory.resolve("config.yml"))
        assertTrue(yaml.contains("config-version: 9"))
        assertTrue(yaml.contains("remote-address: \"bedrock.example.net\""))
        assertTrue(yaml.contains("host-name: \"Build \\\"A\\\"\""))
        assertTrue(yaml.contains("game-mode: Creative"))

        val reloaded = BroadcastProcessManager(temporaryFolder.root.toPath().resolve("broadcaster.jar"), dataDirectory)
        assertEquals(config, reloaded.config())
    }
}
