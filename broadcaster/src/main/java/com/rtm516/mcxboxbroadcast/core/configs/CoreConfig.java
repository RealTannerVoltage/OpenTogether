package com.rtm516.mcxboxbroadcast.core.configs;

import com.rtm516.mcxboxbroadcast.core.Constants;

// OpenTable modification: upstream's version of this file is decorated with
// configurate annotations (@ConfigSerializable, @Comment, @Default*). Those
// annotations come from configurate, which needs java.lang.reflect.AnnotatedType,
// a class Android has never shipped. The annotations were peeled off and the
// schema (field names, defaults) now lives in CoreConfigImpl and ConfigLoader.

public interface CoreConfig {
    SessionConfig session();

    FriendSyncConfig friendSync();

    NotificationConfig notifications();

    boolean debugMode();

    boolean suppressSessionUpdateMessage();

    // Do not change!
    default int configVersion() {
        return Constants.CONFIG_VERSION;
    }

    interface SessionConfig {
        // The address of the server to relay joins to.
        // "auto" uses the address Geyser is bound to, or 127.0.0.1 for standalone.
        String remoteAddress();

        // The port of the server to relay joins to.
        // "auto" uses Geyser's Bedrock port, or 19132 for standalone.
        String remotePort();

        // The amount of time in seconds to update session information.
        // Warning: This can be no lower than 20 due to Xbox rate limits.
        int updateInterval();

        // Should we query the bedrock server to sync the session information.
        boolean queryServer();

        // Fallback to config values if all other server query methods fail.
        boolean configFallback();

        // The data to broadcast over xbox live, this is the default if querying is enabled.
        SessionInfo sessionInfo();

        // When the session fills up a new one is created and the old one is closed.
        // true: Players in the old session lose the friends of friends tag, so their friends can't see the server.
        // false: Players in the old session keep the friends of friends tag, but their friends get an error when trying to join.
        boolean hideOldSessions();

        // Relay IPv6 candidates to the server. When false, IPv6 ICE candidates are
        // stripped from relayed offers so players connect over IPv4.
        boolean allowIpv6();

        interface SessionInfo {
            // The host name to broadcast.
            String hostName();

            // The world name to broadcast.
            String worldName();

            // The game mode to broadcast (Survival, Creative, Adventure).
            default GameMode gameMode() {
                return GameMode.Survival;
            }
            void gameMode(GameMode mode);

            // The current number of players.
            int players();

            // The maximum number of players.
            int maxPlayers();

            enum GameMode {
                Survival,
                Creative,
                Adventure
            }
        }
    }

    interface FriendSyncConfig {
        // The amount of time in seconds between friend sync runs.
        int updateInterval();

        // Should we automatically accept friend requests.
        boolean autoFriend();

        // Should we automatically send an invite when a friend is added.
        boolean initialInvite();

        // Friend expiry settings.
        ExpiryConfig expiry();

        interface ExpiryConfig {
            // Should we unfriend people that haven't joined the server in a while.
            boolean enabled();

            // The amount of time in days before a friend is considered expired.
            int days();

            // How often to check in seconds for expired friends.
            int check();
        }
    }

    interface NotificationConfig {
        // Should we send a message to a slack webhook when the session expires or we can't add someone due to restrictions.
        boolean enabled();

        // The webhook url to send the message to.
        // If you are using discord add "/slack" to the end of the webhook url.
        String webhookUrl();

        // The message to send when the session is expired and needs to be updated.
        String sessionExpiredMessage();

        // The message to send when a friend has restrictions in place that prevent them from being friends with our account.
        String friendRestrictionMessage();
    }
}
