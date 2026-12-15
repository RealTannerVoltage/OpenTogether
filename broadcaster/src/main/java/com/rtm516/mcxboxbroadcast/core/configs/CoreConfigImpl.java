package com.rtm516.mcxboxbroadcast.core.configs;

// OpenTable modification: upstream gets this class for free from the
// configurate interface annotation processor. The processor is part of the
// configurate stack that needs java.lang.reflect.AnnotatedType (which Android
// refuses to ship), so the generated impl is now hand-rolled. Same shape, same
// defaults as the generated one, minus the annotations. The setters are
// package-private and only exist so ConfigLoader can fill the object in
// from the parsed YAML; everything outside the configs package reads getters.

final class CoreConfigImpl implements CoreConfig {
    private SessionConfigImpl session = new SessionConfigImpl();
    private FriendSyncConfigImpl friendSync = new FriendSyncConfigImpl();
    private NotificationConfigImpl notifications = new NotificationConfigImpl();
    private boolean debugMode = false;
    private boolean suppressSessionUpdateMessage = false;

    @Override
    public SessionConfigImpl session() {
        return session;
    }

    @Override
    public FriendSyncConfigImpl friendSync() {
        return friendSync;
    }

    @Override
    public NotificationConfigImpl notifications() {
        return notifications;
    }

    @Override
    public boolean debugMode() {
        return debugMode;
    }

    @Override
    public boolean suppressSessionUpdateMessage() {
        return suppressSessionUpdateMessage;
    }

    void setDebugMode(boolean debugMode) {
        this.debugMode = debugMode;
    }

    void setSuppressSessionUpdateMessage(boolean suppressSessionUpdateMessage) {
        this.suppressSessionUpdateMessage = suppressSessionUpdateMessage;
    }

    static final class SessionConfigImpl implements CoreConfig.SessionConfig {
        private String remoteAddress = "auto";
        private String remotePort = "auto";
        private int updateInterval = 30;
        private boolean queryServer = true;
        private boolean configFallback = false;
        private SessionInfoImpl sessionInfo = new SessionInfoImpl();
        private boolean hideOldSessions = true;
        private boolean allowIpv6 = false;

        @Override
        public String remoteAddress() {
            return remoteAddress;
        }

        @Override
        public String remotePort() {
            return remotePort;
        }

        @Override
        public int updateInterval() {
            return updateInterval;
        }

        @Override
        public boolean queryServer() {
            return queryServer;
        }

        @Override
        public boolean configFallback() {
            return configFallback;
        }

        @Override
        public SessionInfoImpl sessionInfo() {
            return sessionInfo;
        }

        @Override
        public boolean hideOldSessions() {
            return hideOldSessions;
        }

        @Override
        public boolean allowIpv6() {
            return allowIpv6;
        }

        void setRemoteAddress(String remoteAddress) {
            this.remoteAddress = remoteAddress;
        }

        void setRemotePort(String remotePort) {
            this.remotePort = remotePort;
        }

        void setUpdateInterval(int updateInterval) {
            this.updateInterval = updateInterval;
        }

        void setQueryServer(boolean queryServer) {
            this.queryServer = queryServer;
        }

        void setConfigFallback(boolean configFallback) {
            this.configFallback = configFallback;
        }

        void setHideOldSessions(boolean hideOldSessions) {
            this.hideOldSessions = hideOldSessions;
        }

        void setAllowIpv6(boolean allowIpv6) {
            this.allowIpv6 = allowIpv6;
        }
    }

    static final class SessionInfoImpl implements CoreConfig.SessionConfig.SessionInfo {
        private String hostName = "Geyser Test Server";
        private String worldName = "GeyserMC Demo & Test Server";
        private GameMode gameMode = CoreConfig.SessionConfig.SessionInfo.super.gameMode();
        private int players = 0;
        private int maxPlayers = 20;

        @Override
        public String hostName() {
            return hostName;
        }

        @Override
        public String worldName() {
            return worldName;
        }

        @Override
        public GameMode gameMode() {
            return gameMode;
        }

        @Override
        public void gameMode(GameMode mode) {
            this.gameMode = mode;
        }

        @Override
        public int players() {
            return players;
        }

        @Override
        public int maxPlayers() {
            return maxPlayers;
        }

        void setHostName(String hostName) {
            this.hostName = hostName;
        }

        void setWorldName(String worldName) {
            this.worldName = worldName;
        }

        void setPlayers(int players) {
            this.players = players;
        }

        void setMaxPlayers(int maxPlayers) {
            this.maxPlayers = maxPlayers;
        }
    }

    static final class FriendSyncConfigImpl implements CoreConfig.FriendSyncConfig {
        private int updateInterval = 60;
        private boolean autoFriend = true;
        private boolean initialInvite = true;
        private ExpiryConfigImpl expiry = new ExpiryConfigImpl();

        @Override
        public int updateInterval() {
            return updateInterval;
        }

        @Override
        public boolean autoFriend() {
            return autoFriend;
        }

        @Override
        public boolean initialInvite() {
            return initialInvite;
        }

        @Override
        public ExpiryConfigImpl expiry() {
            return expiry;
        }

        void setUpdateInterval(int updateInterval) {
            this.updateInterval = updateInterval;
        }

        void setAutoFriend(boolean autoFriend) {
            this.autoFriend = autoFriend;
        }

        void setInitialInvite(boolean initialInvite) {
            this.initialInvite = initialInvite;
        }
    }

    static final class ExpiryConfigImpl implements CoreConfig.FriendSyncConfig.ExpiryConfig {
        private boolean enabled = true;
        private int days = 15;
        private int check = 1800;

        @Override
        public boolean enabled() {
            return enabled;
        }

        @Override
        public int days() {
            return days;
        }

        @Override
        public int check() {
            return check;
        }

        void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        void setDays(int days) {
            this.days = days;
        }

        void setCheck(int check) {
            this.check = check;
        }
    }

    static final class NotificationConfigImpl implements CoreConfig.NotificationConfig {
        private boolean enabled = false;
        private String webhookUrl = "";
        private String sessionExpiredMessage = "<!here> Xbox Session expired, sign in again to update it.\n"
            + "\n"
            + "Use the following link to sign in: %s\n"
            + "Enter the code: %s";
        private String friendRestrictionMessage = "%s (%s) has restrictions in place that prevent them from being friends with our account.";

        @Override
        public boolean enabled() {
            return enabled;
        }

        @Override
        public String webhookUrl() {
            return webhookUrl;
        }

        @Override
        public String sessionExpiredMessage() {
            return sessionExpiredMessage;
        }

        @Override
        public String friendRestrictionMessage() {
            return friendRestrictionMessage;
        }

        void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        void setWebhookUrl(String webhookUrl) {
            this.webhookUrl = webhookUrl;
        }

        void setSessionExpiredMessage(String sessionExpiredMessage) {
            this.sessionExpiredMessage = sessionExpiredMessage;
        }

        void setFriendRestrictionMessage(String friendRestrictionMessage) {
            this.friendRestrictionMessage = friendRestrictionMessage;
        }
    }
}
