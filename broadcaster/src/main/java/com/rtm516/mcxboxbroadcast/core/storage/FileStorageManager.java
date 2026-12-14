package com.rtm516.mcxboxbroadcast.core.storage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.util.stream.Stream;

public class FileStorageManager implements StorageManager {
    private final String cacheFolder;
    private final String screenshotPath;
    private final PlayerHistoryStorage playerHistoryStorage;

    public FileStorageManager(String cacheFolder, String screenshotPath) {
        this(cacheFolder, screenshotPath, null);
    }

    private FileStorageManager(String cacheFolder, String screenshotPath, PlayerHistoryStorage playerHistoryStorage) {
        this.cacheFolder = cacheFolder;
        this.screenshotPath = screenshotPath;

        try {
            Files.createDirectories(Paths.get(cacheFolder));
        } catch (IOException e) {
            throw new RuntimeException("Failed to create cache folder", e);
        }

        this.playerHistoryStorage = playerHistoryStorage != null ? playerHistoryStorage : createPlayerHistoryStorage(cacheFolder);
    }

    /**
     * OpenTable modification of upstream code: sqlite-jdbc only ships desktop native
     * libraries, so on platforms where it can't load (e.g. Android) fall back to a
     * simple file-based player history store in the same cache folder.
     */
    private static PlayerHistoryStorage createPlayerHistoryStorage(String cacheFolder) {
        try {
            return new SqlitePlayerHistoryStorage(Paths.get(cacheFolder, "player_history.db"));
        } catch (Throwable e) {
            return new FilePlayerHistoryStorage(Paths.get(cacheFolder, "player_history"));
        }
    }

    private String read(String file) throws IOException {
        Path cacheFile = Paths.get(cacheFolder, file);
        if (!Files.exists(cacheFile)) {
            return "";
        }
        // OpenTable modification of upstream code: avoid Files.readString (unavailable on older Android)
        return new String(Files.readAllBytes(cacheFile), java.nio.charset.StandardCharsets.UTF_8);
    }

    private void write(String file, String data) throws IOException {
        Path filePath = Paths.get(cacheFolder, file);
        // Cleanup the file if the data is empty
        if (data == null || data.trim().isEmpty()) {
            Files.deleteIfExists(filePath);
            return;
        }

        // OpenTable modification of upstream code: avoid Files.writeString (unavailable on older Android)
        Files.write(filePath, data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }


    @Override
    public String cache() throws IOException {
        return read("cache.json");
    }

    @Override
    public void cache(String data) throws IOException {
        write("cache.json", data);
    }

    @Override
    public String subSessions() throws IOException {
        return read("sub_sessions.json");
    }

    @Override
    public void subSessions(String data) throws IOException {
        write("sub_sessions.json", data);
    }

    @Override
    public String lastSessionResponse() throws IOException {
        return read("lastSessionResponse.json");
    }

    @Override
    public void lastSessionResponse(String data) throws IOException {
        write("lastSessionResponse.json", data);
    }

    @Override
    public String currentSessionResponse() throws IOException {
        return read("currentSessionResponse.json");
    }

    @Override
    public void currentSessionResponse(String data) throws IOException {
        write("currentSessionResponse.json", data);
    }

    @Override
    public StorageManager subSession(String id) {
        return new FileStorageManager(Paths.get(cacheFolder, id).toString(), screenshotPath, playerHistoryStorage);
    }

    @Override
    public File screenshot() {
        return new File(screenshotPath);
    }

    @Override
    public void cleanup() throws IOException {
        Path cache = Paths.get(cacheFolder);
        try (Stream<Path> files = Files.walk(cache)) {
            files.map(Path::toFile)
                .forEach(File::delete);
            cache.toFile().delete();
        }
    }

    @Override
    public PlayerHistoryStorage playerHistory() {
        return playerHistoryStorage;
    }

    public static class SqlitePlayerHistoryStorage implements PlayerHistoryStorage {
        private Connection connection;

        public SqlitePlayerHistoryStorage(Path dbFile) {
            try {
                Class.forName("org.sqlite.JDBC");

                connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile);

                try (Statement createPlayersTable = connection.createStatement()) {
                    createPlayersTable.executeUpdate("CREATE TABLE IF NOT EXISTS players (xuid VARCHAR(32), lastSeen INTEGER, PRIMARY KEY(xuid));");
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to setup player history database", e);
            }
        }

        @Override
        public void lastSeen(String xuid, Instant lastSeen) throws IOException {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("INSERT OR REPLACE INTO players (xuid, lastSeen) VALUES ('" + xuid + "', " + lastSeen.getEpochSecond() + ");");
            } catch (Exception e) {
                throw new IOException("Failed to update player history for xuid: " + xuid, e);
            }
        }

        @Override
        public Instant lastSeen(String xuid) throws IOException {
            try (Statement statement = connection.createStatement()) {
                var resultSet = statement.executeQuery("SELECT lastSeen FROM players WHERE xuid = '" + xuid + "';");
                if (resultSet.next()) {
                    long lastSeenEpoch = resultSet.getLong("lastSeen");
                    return Instant.ofEpochSecond(lastSeenEpoch);
                } else {
                    return null;
                }
            } catch (Exception e) {
                throw new IOException("Failed to retrieve player history for xuid: " + xuid, e);
            }
        }

        @Override
        public void clear(String xuid) throws IOException {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM players WHERE xuid = '" + xuid + "';");
            } catch (Exception e) {
                throw new IOException("Failed to remove player history for xuid: " + xuid, e);
            }
        }
    }

    /**
     * OpenTable modification of upstream code: simple file-per-xuid fallback used
     * where sqlite-jdbc is unavailable.
     */
    public static class FilePlayerHistoryStorage implements PlayerHistoryStorage {
        private final Path folder;

        public FilePlayerHistoryStorage(Path folder) {
            try {
                Files.createDirectories(folder);
            } catch (IOException e) {
                throw new RuntimeException("Failed to create player history folder", e);
            }
            this.folder = folder;
        }

        private Path file(String xuid) {
            // XUIDs are numeric strings; sanitize anyway to keep it a safe file name
            String safe = xuid.replaceAll("[^A-Za-z0-9_-]", "_");
            return folder.resolve(safe);
        }

        @Override
        public Instant lastSeen(String xuid) throws IOException {
            Path file = file(xuid);
            if (!Files.exists(file)) {
                return null;
            }
            try {
                return Instant.ofEpochSecond(Long.parseLong(new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8).trim()));
            } catch (NumberFormatException e) {
                return null;
            }
        }

        @Override
        public void lastSeen(String xuid, Instant lastSeen) throws IOException {
            Files.write(file(xuid), Long.toString(lastSeen.getEpochSecond()).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        @Override
        public void clear(String xuid) throws IOException {
            Files.deleteIfExists(file(xuid));
        }
    }
}
