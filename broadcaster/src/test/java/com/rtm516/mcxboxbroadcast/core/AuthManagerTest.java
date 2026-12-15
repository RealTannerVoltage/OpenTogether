package com.rtm516.mcxboxbroadcast.core;

import com.rtm516.mcxboxbroadcast.core.notifications.NotificationManager;
import com.rtm516.mcxboxbroadcast.core.storage.StorageManager;
import org.junit.Test;

import java.io.File;
import java.time.Instant;

import static org.junit.Assert.assertNull;

/**
 * Before sign-in completes there is no auth manager and therefore no Xbox
 * profile at all. Reading the profile has to come back as "nothing there"
 * instead of a NullPointerException.
 */
public class AuthManagerTest {

    private static final Logger QUIET = new Logger() {
        public void info(String message) {
        }

        public void warn(String message) {
        }

        public void error(String message) {
        }

        public void error(String message, Throwable ex) {
        }

        public void debug(String message) {
        }

        public Logger prefixed(String prefixString) {
            return this;
        }
    };

    private static final NotificationManager NO_NOTIFICATIONS = new NotificationManager() {
        public void sendSessionExpiredNotification(String verificationUri, String userCode) {
        }

        public void sendFriendRestrictionNotification(String username, String xuid) {
        }
    };

    private static final StorageManager NO_STORAGE = new StorageManager() {
        public String cache() {
            return "";
        }

        public void cache(String data) {
        }

        public String subSessions() {
            return "";
        }

        public void subSessions(String data) {
        }

        public String lastSessionResponse() {
            return "";
        }

        public void lastSessionResponse(String data) {
        }

        public String currentSessionResponse() {
            return "";
        }

        public void currentSessionResponse(String data) {
        }

        public StorageManager subSession(String id) {
            return this;
        }

        public File screenshot() {
            return new File("screenshot.jpg");
        }

        public void cleanup() {
        }

        public PlayerHistoryStorage playerHistory() {
            return new PlayerHistoryStorage() {
                public Instant lastSeen(String xuid) {
                    return null;
                }

                public void lastSeen(String xuid, Instant lastSeen) {
                }

                public void clear(String xuid) {
                }
            };
        }
    };

    @Test
    public void profileReadsBeforeSignInReportNullInsteadOfCrashing() {
        AuthManager authManager = new AuthManager(NO_NOTIFICATIONS, NO_STORAGE, QUIET);

        assertNull(authManager.getGamertag());
        assertNull(authManager.getXuid());
    }

    @Test
    public void forcedTokenRefreshBeforeSignInIsANoOpNotACrash() {
        AuthManager authManager = new AuthManager(NO_NOTIFICATIONS, NO_STORAGE, QUIET);

        // No auth manager yet: nothing to refresh, and that must not throw
        authManager.forceRefreshXstsToken();
    }
}
