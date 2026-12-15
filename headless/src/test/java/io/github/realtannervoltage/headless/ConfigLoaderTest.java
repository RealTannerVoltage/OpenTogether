package io.github.realtannervoltage.headless;

import com.rtm516.mcxboxbroadcast.core.configs.ConfigLoader;
import com.rtm516.mcxboxbroadcast.core.configs.CoreConfig;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The config loader used to go through configurate, which needs
 * java.lang.reflect.AnnotatedType. Android has never shipped that class, so
 * on a phone the app died with "Failed resolution of:
 * Ljava/lang/reflect/AnnotatedType;" the moment a broadcast started. These
 * tests pin down the snakeyaml-based loader that replaced it: same file
 * format, same defaults, migrations still work.
 */
public class ConfigLoaderTest {
    @Test
    public void currentVersionConfigLoads() throws IOException {
        Path file = Files.createTempFile("ot-config", ".yml");
        Files.write(file, Arrays.asList(
            "config-version: 9",
            "session:",
            "  remote-address: 10.0.0.5",
            "  remote-port: 19133",
            "  session-info:",
            "    host-name: \"My Broadcast\"",
            "    world-name: \"My World\"",
            "    game-mode: Creative",
            "    max-players: 42"
        ), StandardCharsets.UTF_8);

        CoreConfig config = ConfigLoader.loadConfig(file.toFile(), "Standalone");

        assertEquals("10.0.0.5", config.session().remoteAddress());
        assertEquals("19133", config.session().remotePort());
        assertEquals("My Broadcast", config.session().sessionInfo().hostName());
        assertEquals("My World", config.session().sessionInfo().worldName());
        assertEquals(CoreConfig.SessionConfig.SessionInfo.GameMode.Creative, config.session().sessionInfo().gameMode());
        assertEquals(42, config.session().sessionInfo().maxPlayers());

        // Untouched fields keep their defaults
        assertTrue(config.session().queryServer());
        assertEquals(30, config.session().updateInterval());
        assertEquals(60, config.friendSync().updateInterval());
        assertTrue(config.friendSync().autoFriend());
        assertEquals(15, config.friendSync().expiry().days());
        assertEquals("<!here> Xbox Session expired, sign in again to update it.\n"
            + "\n"
            + "Use the following link to sign in: %s\n"
            + "Enter the code: %s", config.notifications().sessionExpiredMessage());

        Files.delete(file);
    }

    @Test
    public void missingFileCreatesDefaults() throws IOException {
        Path file = Files.createTempFile("ot-config", ".yml");
        Files.delete(file);

        CoreConfig config = ConfigLoader.loadConfig(file.toFile(), "Standalone");

        assertEquals("auto", config.session().remoteAddress());
        assertEquals("auto", config.session().remotePort());
        assertEquals(CoreConfig.SessionConfig.SessionInfo.GameMode.Survival, config.session().sessionInfo().gameMode());

        // A fresh file should have been written back with the defaults
        assertTrue("loadConfig should create the file when it is missing", Files.exists(file));
        String written = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(written.contains("config-version: 9"));
        assertTrue(written.contains("remote-address: auto"));

        Files.delete(file);
    }

    @Test
    public void oldConfigMigratesForward() throws IOException {
        Path file = Files.createTempFile("ot-config", ".yml");
        // A v1 extension-style config: remote-address was the broadcast
        // address back then, so the v7 migration resets it to auto.
        Files.write(file, Arrays.asList(
            "config-version: 1",
            "remote-address: 192.168.1.10",
            "remote-port: 19132",
            "debug-log: true",
            "friend-sync:",
            "  should-expire: false",
            "  expire-days: 7"
        ), StandardCharsets.UTF_8);

        CoreConfig config = ConfigLoader.loadConfig(file.toFile(), "Standalone");

        // v7 reset the old broadcast address to auto
        assertEquals("auto", config.session().remoteAddress());
        assertEquals("auto", config.session().remotePort());
        // v2 renamed debug-log
        assertTrue(config.debugMode());
        // v2 moved expiry settings under friend-sync.expiry
        assertTrue(!config.friendSync().expiry().enabled());
        assertEquals(7, config.friendSync().expiry().days());
        // v9 config was written back after the migration
        String written = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(written.contains("config-version: 9"));

        Files.delete(file);
    }

    @Test
    public void v6AddressMigrationMovesIpOutOfSessionInfo() throws IOException {
        Path file = Files.createTempFile("ot-config", ".yml");
        Files.write(file, Arrays.asList(
            "config-version: 6",
            "session:",
            "  session-info:",
            "    ip: 172.16.0.1",
            "    port: 19132"
        ), StandardCharsets.UTF_8);

        CoreConfig config = ConfigLoader.loadConfig(file.toFile(), "Standalone");

        assertEquals("172.16.0.1", config.session().remoteAddress());
        assertEquals("19132", config.session().remotePort());

        Files.delete(file);
    }

    @Test
    public void systemPropertiesOverrideConfig() throws IOException {
        Path file = Files.createTempFile("ot-config", ".yml");
        Files.write(file, Arrays.asList(
            "config-version: 9",
            "session:",
            "  remote-address: 10.0.0.5"
        ), StandardCharsets.UTF_8);

        System.setProperty("mcxboxbroadcast.remote.address", "10.9.9.9");
        try {
            CoreConfig config = ConfigLoader.loadConfig(file.toFile(), "Standalone");
            assertEquals("10.9.9.9", config.session().remoteAddress());
        } finally {
            System.clearProperty("mcxboxbroadcast.remote.address");
        }

        Files.delete(file);
    }

    @Test
    public void emptyConfigFileStillLoads() throws IOException {
        Path file = Files.createTempFile("ot-config", ".yml");

        CoreConfig config = ConfigLoader.loadConfig(file.toFile(), "Standalone");

        assertNotNull(config);
        assertEquals("auto", config.session().remoteAddress());

        Files.delete(file);
    }
}
