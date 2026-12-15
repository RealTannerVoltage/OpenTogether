package com.rtm516.mcxboxbroadcast.core.configs;

import com.rtm516.mcxboxbroadcast.core.Constants;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Loads the broadcaster config.
 *
 * OpenTable modification: upstream loads this through configurate, whose
 * objectmapping layer is built on geantyref, which is built on
 * java.lang.reflect.AnnotatedType. Android has never shipped that class, so
 * configurate explodes the moment a broadcast starts. This loader speaks
 * snakeyaml directly and maps the tree into {@link CoreConfigImpl} by hand,
 * keeping the same file format, defaults and version migrations.
 */
public class ConfigLoader {
    // Upgrades a config from version N-1 to version N. Steps without an entry
    // here (3, 4, 8) were pure additions handled by the defaults below.
    private static final Map<Integer, UnaryOperator<Map<String, Object>>> MIGRATIONS = new HashMap<>();

    static {
        MIGRATIONS.put(2, ConfigLoader::migrateTo2);
        MIGRATIONS.put(6, ConfigLoader::migrateTo6);
        MIGRATIONS.put(7, ConfigLoader::migrateTo7);
        MIGRATIONS.put(9, ConfigLoader::migrateTo9);
    }

    public static CoreConfig loadConfig(File configFile, String platformName) throws IOException {
        Map<String, Object> root = readYaml(configFile);

        int currentVersion = root == null ? 0 : asInt(root.get("config-version"), 0);
        int version = currentVersion;
        while (root != null && version < Constants.CONFIG_VERSION) {
            version++;
            UnaryOperator<Map<String, Object>> step = MIGRATIONS.get(version);
            if (step != null) {
                root = step.apply(root);
            }
        }

        // System properties override the config, same keys upstream honours.
        Map<String, Object> sessionOverrides = new HashMap<>();
        putProperty(sessionOverrides, "mcxboxbroadcast.remote.address", "remote-address");
        putProperty(sessionOverrides, "mcxboxbroadcast.remote.port", "remote-port");

        CoreConfig config = toConfig(root, sessionOverrides);

        if (root == null || version != currentVersion) {
            save(configFile, config);
        }

        return config;
    }

    private static void putProperty(Map<String, Object> overrides, String property, String key) {
        String value = System.getProperty(property, "");
        if (!value.isEmpty()) {
            overrides.put(key, value);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> readYaml(File configFile) throws IOException {
        if (!configFile.exists()) {
            return null;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8)) {
            Object loaded = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
            return loaded instanceof Map ? (Map<String, Object>) loaded : null;
        }
    }

    private static CoreConfig toConfig(Map<String, Object> root, Map<String, Object> sessionOverrides) {
        CoreConfigImpl config = new CoreConfigImpl();
        if (root == null) {
            return config;
        }

        CoreConfigImpl.SessionConfigImpl session = config.session();
        Map<String, Object> sessionNode = child(root, "session");
        if (sessionNode != null) {
            String remoteAddress = overrideOrString(sessionNode, sessionOverrides, "remote-address");
            if (remoteAddress != null) session.setRemoteAddress(remoteAddress);

            String remotePort = overrideOrString(sessionNode, sessionOverrides, "remote-port");
            if (remotePort != null) session.setRemotePort(remotePort);

            Integer updateInterval = asBoundedInt(sessionNode.get("update-interval"), 20, null);
            if (updateInterval != null) session.setUpdateInterval(updateInterval);

            Boolean queryServer = asBool(sessionNode.get("query-server"));
            if (queryServer != null) session.setQueryServer(queryServer);

            Boolean configFallback = asBool(sessionNode.get("config-fallback"));
            if (configFallback != null) session.setConfigFallback(configFallback);

            Boolean hideOldSessions = asBool(sessionNode.get("hide-old-sessions"));
            if (hideOldSessions != null) session.setHideOldSessions(hideOldSessions);

            Boolean allowIpv6 = asBool(sessionNode.get("allow-ipv6"));
            if (allowIpv6 != null) session.setAllowIpv6(allowIpv6);

            Map<String, Object> infoNode = child(sessionNode, "session-info");
            if (infoNode != null) {
                CoreConfigImpl.SessionInfoImpl info = session.sessionInfo();

                String hostName = asString(infoNode.get("host-name"));
                if (hostName != null) info.setHostName(hostName);

                String worldName = asString(infoNode.get("world-name"));
                if (worldName != null) info.setWorldName(worldName);

                GameModeHolder.gameMode(info, infoNode.get("game-mode"));

                Integer players = asInt(infoNode.get("players"), 0);
                if (players != null) info.setPlayers(players);

                Integer maxPlayers = asInt(infoNode.get("max-players"), 1);
                if (maxPlayers != null) info.setMaxPlayers(maxPlayers);
            }
        }

        CoreConfigImpl.FriendSyncConfigImpl friendSync = config.friendSync();
        Map<String, Object> friendSyncNode = child(root, "friend-sync");
        if (friendSyncNode != null) {
            Integer updateInterval = asBoundedInt(friendSyncNode.get("update-interval"), 20, null);
            if (updateInterval != null) friendSync.setUpdateInterval(updateInterval);

            Boolean autoFriend = asBool(friendSyncNode.get("auto-friend"));
            if (autoFriend != null) friendSync.setAutoFriend(autoFriend);

            Boolean initialInvite = asBool(friendSyncNode.get("initial-invite"));
            if (initialInvite != null) friendSync.setInitialInvite(initialInvite);

            Map<String, Object> expiryNode = child(friendSyncNode, "expiry");
            if (expiryNode != null) {
                CoreConfigImpl.ExpiryConfigImpl expiry = friendSync.expiry();

                Boolean enabled = asBool(expiryNode.get("enabled"));
                if (enabled != null) expiry.setEnabled(enabled);

                Integer days = asBoundedInt(expiryNode.get("days"), 1, null);
                if (days != null) expiry.setDays(days);

                Integer check = asBoundedInt(expiryNode.get("check"), 1, null);
                if (check != null) expiry.setCheck(check);
            }
        }

        CoreConfigImpl.NotificationConfigImpl notifications = config.notifications();
        Map<String, Object> notificationsNode = child(root, "notifications");
        if (notificationsNode != null) {
            Boolean enabled = asBool(notificationsNode.get("enabled"));
            if (enabled != null) notifications.setEnabled(enabled);

            String webhookUrl = asString(notificationsNode.get("webhook-url"));
            if (webhookUrl != null) notifications.setWebhookUrl(webhookUrl);

            String sessionExpiredMessage = asString(notificationsNode.get("session-expired-message"));
            if (sessionExpiredMessage != null) notifications.setSessionExpiredMessage(sessionExpiredMessage);

            String friendRestrictionMessage = asString(notificationsNode.get("friend-restriction-message"));
            if (friendRestrictionMessage != null) notifications.setFriendRestrictionMessage(friendRestrictionMessage);
        }

        Boolean debugMode = asBool(root.get("debug-mode"));
        if (debugMode != null) config.setDebugMode(debugMode);

        Boolean suppressSessionUpdateMessage = asBool(root.get("suppress-session-update-message"));
        if (suppressSessionUpdateMessage != null) config.setSuppressSessionUpdateMessage(suppressSessionUpdateMessage);

        return config;
    }

    // Small shim so the game-mode mapping can sit next to the other field
    // mappings without a giant type name in the middle of the method.
    private static final class GameModeHolder {
        static void gameMode(CoreConfigImpl.SessionInfoImpl info, Object raw) {
            String value = asString(raw);
            if (value == null) {
                return;
            }
            for (CoreConfig.SessionConfig.SessionInfo.GameMode mode : CoreConfig.SessionConfig.SessionInfo.GameMode.values()) {
                if (mode.name().equalsIgnoreCase(value)) {
                    info.gameMode(mode);
                    return;
                }
            }
            // Unknown mode: keep the default, same spirit as upstream's mapper
            // shrugging at a value it can't parse.
        }
    }

    private static void save(File configFile, CoreConfig config) throws IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("config-version", Constants.CONFIG_VERSION);

        Map<String, Object> session = new LinkedHashMap<>();
        session.put("remote-address", config.session().remoteAddress());
        session.put("remote-port", config.session().remotePort());
        session.put("update-interval", config.session().updateInterval());
        session.put("query-server", config.session().queryServer());
        session.put("config-fallback", config.session().configFallback());

        Map<String, Object> sessionInfo = new LinkedHashMap<>();
        sessionInfo.put("host-name", config.session().sessionInfo().hostName());
        sessionInfo.put("world-name", config.session().sessionInfo().worldName());
        sessionInfo.put("game-mode", config.session().sessionInfo().gameMode().name());
        sessionInfo.put("players", config.session().sessionInfo().players());
        sessionInfo.put("max-players", config.session().sessionInfo().maxPlayers());
        session.put("session-info", sessionInfo);

        session.put("hide-old-sessions", config.session().hideOldSessions());
        session.put("allow-ipv6", config.session().allowIpv6());
        root.put("session", session);

        Map<String, Object> friendSync = new LinkedHashMap<>();
        friendSync.put("update-interval", config.friendSync().updateInterval());
        friendSync.put("auto-friend", config.friendSync().autoFriend());
        friendSync.put("initial-invite", config.friendSync().initialInvite());

        Map<String, Object> expiry = new LinkedHashMap<>();
        expiry.put("enabled", config.friendSync().expiry().enabled());
        expiry.put("days", config.friendSync().expiry().days());
        expiry.put("check", config.friendSync().expiry().check());
        friendSync.put("expiry", expiry);
        root.put("friend-sync", friendSync);

        Map<String, Object> notifications = new LinkedHashMap<>();
        notifications.put("enabled", config.notifications().enabled());
        notifications.put("webhook-url", config.notifications().webhookUrl());
        notifications.put("session-expired-message", config.notifications().sessionExpiredMessage());
        notifications.put("friend-restriction-message", config.notifications().friendRestrictionMessage());
        root.put("notifications", notifications);

        root.put("debug-mode", config.debugMode());
        root.put("suppress-session-update-message", config.suppressSessionUpdateMessage());

        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setIndent(2);
        File parent = configFile.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(configFile), StandardCharsets.UTF_8)) {
            new Yaml(options).dump(root, writer);
        }
    }

    // Migration history, ported from the versioned transformer upstream had.
    // The comments below describe what each bump did to old config files.

    // v1 -> v2: flat keys moved under their sections, a few renames.
    private static Map<String, Object> migrateTo2(Map<String, Object> root) {
        Map<String, Object> session = childOrEmpty(root, "session");
        for (String key : new String[]{"remote-address", "remote-port", "update-interval"}) {
            moveKey(root, session, key);
        }
        renameKey(root, "suppress-session-update-info", "suppress-session-update-message");
        renameKey(root, "debug-log", "debug-mode");
        renameKey(root, "slack-webhook", "notifications");

        Map<String, Object> friendSync = childOrEmpty(root, "friend-sync");
        Map<String, Object> expiry = childOrEmpty(friendSync, "expiry");
        moveKey(friendSync, expiry, "should-expire", "enabled");
        moveKey(friendSync, expiry, "expire-days", "days");
        moveKey(friendSync, expiry, "expire-check", "check");
        return root;
    }

    // v5 -> v6: ice-port-range is gone.
    private static Map<String, Object> migrateTo6(Map<String, Object> root) {
        Map<String, Object> session = child(root, "session");
        if (session != null) {
            session.remove("ice-port-range");
        }
        return root;
    }

    // v6 -> v7: the server address moved out of session-info.
    private static Map<String, Object> migrateTo7(Map<String, Object> root) {
        Map<String, Object> session = child(root, "session");
        if (session == null) {
            return root;
        }
        Map<String, Object> sessionInfo = child(session, "session-info");
        if (sessionInfo != null && sessionInfo.containsKey("ip")) {
            session.put("remote-address", sessionInfo.remove("ip"));
            session.put("remote-port", sessionInfo.remove("port"));
        } else {
            // Extension-style config: these were the public address to
            // broadcast, so reset them to auto.
            session.remove("remote-address");
            session.remove("remote-port");
        }
        return root;
    }

    // v8 -> v9: web-query-fallback is gone.
    private static Map<String, Object> migrateTo9(Map<String, Object> root) {
        Map<String, Object> session = child(root, "session");
        if (session != null) {
            session.remove("web-query-fallback");
        }
        return root;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> child(Map<String, Object> parent, String key) {
        Object value = parent.get(key);
        return value instanceof Map ? (Map<String, Object>) value : null;
    }

    private static Map<String, Object> childOrEmpty(Map<String, Object> parent, String key) {
        Map<String, Object> child = child(parent, key);
        if (child == null) {
            child = new LinkedHashMap<>();
            parent.put(key, child);
        }
        return child;
    }

    private static void moveKey(Map<String, Object> from, Map<String, Object> to, String key) {
        moveKey(from, to, key, key);
    }

    private static void moveKey(Map<String, Object> from, Map<String, Object> to, String key, String newKey) {
        Object value = from.remove(key);
        if (value != null) {
            to.put(newKey, value);
        }
    }

    private static void renameKey(Map<String, Object> parent, String from, String to) {
        if (parent.containsKey(from)) {
            parent.put(to, parent.remove(from));
        }
    }

    private static String overrideOrString(Map<String, Object> node, Map<String, Object> overrides, String key) {
        if (overrides.containsKey(key)) {
            return String.valueOf(overrides.get(key));
        }
        return asString(node.get(key));
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Boolean asBool(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof String s) {
            if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
            if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        }
        return null;
    }

    private static Integer asInt(Object value, Integer fallback) {
        if (value instanceof Number n) {
            return n.intValue();
        }
        if (value instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    // Clamps to a documented minimum instead of throwing, because a config
    // that says "update every 5 seconds" should be slow, not fatal.
    private static Integer asBoundedInt(Object value, int min, Integer fallback) {
        Integer parsed = asInt(value, fallback);
        if (parsed != null && parsed < min) {
            return min;
        }
        return parsed;
    }
}
