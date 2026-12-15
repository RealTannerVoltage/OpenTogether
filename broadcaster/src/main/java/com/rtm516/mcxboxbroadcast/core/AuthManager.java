package com.rtm516.mcxboxbroadcast.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rtm516.mcxboxbroadcast.core.exceptions.AgeVerificationException;
import com.rtm516.mcxboxbroadcast.core.notifications.NotificationManager;
import com.rtm516.mcxboxbroadcast.core.storage.StorageManager;
import net.lenni0451.commons.httpclient.HttpClient;
import net.raphimc.minecraftauth.MinecraftAuth;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;
import net.raphimc.minecraftauth.msa.model.MsaDeviceCode;
import net.raphimc.minecraftauth.msa.service.impl.DeviceCodeMsaAuthService;
import net.raphimc.minecraftauth.util.MinecraftAuth4To5Migrator;
import net.raphimc.minecraftauth.util.http.exception.InformativeHttpRequestException;
import net.raphimc.minecraftauth.xbl.model.XblUserProfile;

import java.io.IOException;
import java.util.function.Consumer;

public class AuthManager {
    private final NotificationManager notificationManager;
    private final StorageManager storageManager;
    private final Logger logger;

    private BedrockAuthManager authManager;
    private Runnable onDeviceTokenRefreshCallback;

    /**
     * OpenTable modification of upstream code: pick a HTTP executor that works
     * on the current platform. MinecraftAuth's default client needs
     * java.net.http, which old Android versions don't provide, so fall back to
     * the library's URL connection executor there.
     */
    private static HttpClient createHttpClient() {
        try {
            Class.forName("java.net.http.HttpClient");
            return MinecraftAuth.createHttpClient();
        } catch (ClassNotFoundException unavailable) {
            return new HttpClient(net.lenni0451.commons.httpclient.executor.ExecutorType.URL_CONNECTION);
        }
    }

    /**
     * Create an instance of AuthManager
     *
     * @param notificationManager The notification manager to use for sending messages
     * @param storageManager      The storage manager to use for storing data
     * @param logger              The logger to use for outputting messages
     */
    public AuthManager(NotificationManager notificationManager, StorageManager storageManager, Logger logger) {
        this.notificationManager = notificationManager;
        this.storageManager = storageManager;
        this.logger = logger.prefixed("Auth");

        this.authManager = null;
    }

    /**
     * Follow the auth flow to get the Xbox token and store it
     */
    private void initialise(boolean isReauth) {
        HttpClient httpClient = createHttpClient();

        // Try to load xboxToken from cache.json if is not already loaded
        if (authManager == null) {
            try {
                String cacheData = storageManager.cache();
                if (!cacheData.trim().isEmpty()) {
                    JsonObject json = JsonParser.parseString(cacheData).getAsJsonObject();
                    
                    // v4
                    if (!json.has("_saveVersion")) {
                        logger.info("Migrating auth data from v4 to v5...");
                        try {
                            json = MinecraftAuth4To5Migrator.migrateBedrockSave(json);
                        } catch (Throwable e) {
                            logger.error("Failed to migrate auth data", e);
                            json = null; // Force re-login
                        }
                    }

                    if (json != null) {
                        authManager = BedrockAuthManager.fromJson(httpClient, Constants.BEDROCK_CODEC.getMinecraftVersion(), json);
                    }
                }
            } catch (Exception e) {
                logger.error("Failed to load cache.json", e);
            }
        }

        try {
            // Login if not already loaded
            if (authManager == null) {
                // Explicitly define the callback to assist type inference for the generic T
                Consumer<MsaDeviceCode> deviceCodeCallback = msaDeviceCode -> {
                    logger.info("To sign in, use a web browser to open the page " + msaDeviceCode.getVerificationUri() + " and enter the code " + msaDeviceCode.getUserCode() + " to authenticate.");
                    notificationManager.sendSessionExpiredNotification(msaDeviceCode.getVerificationUri(), msaDeviceCode.getUserCode());
                };

                authManager = BedrockAuthManager.create(httpClient, Constants.BEDROCK_CODEC.getMinecraftVersion())
                        .login(DeviceCodeMsaAuthService::new, deviceCodeCallback);
            }

            // Ensure tokens are fresh
            refreshTokens();

            // Set up listener for saving
            authManager.getChangeListeners().add(this::saveToCache);
            saveToCache();

            // Setup device token refresh callback
            if (onDeviceTokenRefreshCallback != null) {
                authManager.getXblDeviceToken().getChangeListeners().add(onDeviceTokenRefreshCallback::run);
            }
        } catch (Exception e) {
            // Dont log age verification errors as they are handled elsewhere
            if (e instanceof AgeVerificationException) {
                return;
            }

            // The login was cancelled, such as by removing the sub-session
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
                logger.info("Login cancelled");
                return;
            }

            if (e.getMessage() != null && e.getMessage().contains("invalid_grant")) {
                if (isReauth) {
                    // Already cleared cache and re-ran device code, still invalid_grant
                    logger.error("Re-auth still failed with invalid_grant. Sign in with username and password, not a passwordless method.", e);
                    return;
                }

                logger.warn("Auth grant expired, clearing cache and re-authenticating...");

                // Clear any cache and ignore errors
                try {
                    storageManager.cache("");
                } catch (IOException ignored) {}

                // Clear the auth manager and restart the initialise process
                authManager = null;
                initialise(true);
                return;
            }

            logger.error("Failed to get/refresh auth token", e);
        }
    }

    private void refreshTokens() throws IOException, AgeVerificationException {
        try {
            // Requesting up-to-date tokens will automatically refresh them if expired
            authManager.getXboxLiveXstsToken().getUpToDate();
            authManager.getPlayFabToken().getUpToDate();
        } catch (InformativeHttpRequestException e) {
            if (e.getMessage().contains("agecheck")) {
                throw new AgeVerificationException("Authentication failed due to age verification requirement", e);
            } else {
                throw e; // Rethrow if it's a different error
            }
        }

        // OpenTable modification: the Xbox profile is optional account data. Some
        // Microsoft accounts have no XBL profile at all, and on the rest it can
        // still be missing while it loads. Failing to fetch one is not an auth
        // failure, so say so and keep going without it.
        try {
            authManager.getXboxUserProfile().getUpToDate();
        } catch (InformativeHttpRequestException e) {
            if (e.getMessage().contains("agecheck")) {
                throw new AgeVerificationException("Authentication failed due to age verification requirement", e);
            }
            logger.warn("No Xbox profile available (" + e.getMessage() + "), continuing without a gamertag");
        } catch (Exception e) {
            logger.warn("No Xbox profile available (" + e + "), continuing without a gamertag");
        }
    }

    private void saveToCache() {
        try {
            storageManager.cache(BedrockAuthManager.toJson(authManager).toString());
        } catch (Exception e) {
            logger.error("Failed to save auth cache", e);
        }
    }

    /**
     * Get the authenticated BedrockAuthManager.
     * Initializes the manager if it hasn't been already.
     *
     * @return The BedrockAuthManager
     */
    public BedrockAuthManager getManager() {
        if (authManager == null) {
            initialise(false);
        }

        try {
            // Ensure we have fresh tokens
            refreshTokens();
        } catch (IOException e) {
            logger.error("Failed to refresh tokens", e);
            // Try to re-initialize (force login if refresh failed fatally)
            initialise(false);
        }
        return authManager;
    }

    public String getPlayfabSessionTicket() {
        if (authManager == null) {
            initialise(false);
        }
        try {
            return authManager.getPlayFabToken().getUpToDate().getSessionTicket();
        } catch (IOException e) {
            logger.error("Failed to get PlayFab session ticket", e);
            return null;
        }
    }

    /**
     * Set a callback to be executed when the device token has been refreshed.
     *
     * @param onDeviceTokenRefreshCallback The callback to execute on device token refresh
     */
    public void setOnDeviceTokenRefreshCallback(Runnable onDeviceTokenRefreshCallback) {
        this.onDeviceTokenRefreshCallback = onDeviceTokenRefreshCallback;
        if (authManager != null) {
            authManager.getXblDeviceToken().getChangeListeners().add(onDeviceTokenRefreshCallback::run);
        }
    }

    /**
     * OpenTable modification: force a fresh Xbox Live XSTS token even if the
     * cached one doesn't think it is expired yet. RTA answers HTTP 401 when
     * the token is stale or revoked, and Holder.getUpToDate() happily hands
     * such a token back because its own clock says it is still good.
     *
     * @throws IOException If Xbox refuses to issue a fresh token
     */
    public void forceRefreshXstsToken() throws IOException {
        if (authManager == null) {
            logger.debug("Not signed in yet, so there is no Xbox token to refresh");
            return;
        }
        authManager.getXboxLiveXstsToken().refresh();
    }

    /**
     * Get the Gamertag of the current user
     *
     * @return The Gamertag of the current user, or null when the account has no Xbox profile (yet)
     */
    public String getGamertag() {
        return gamertagOf(cachedXboxProfile());
    }

    /**
     * Get the XUID of the current user
     *
     * @return The XUID of the current user, or null when the account has no Xbox profile (yet)
     */
    public String getXuid() {
        return xuidOf(cachedXboxProfile());
    }

    /**
     * OpenTable modification of upstream code: an Xbox profile is optional
     * account data. The holder behind it returns null while the profile is
     * still loading and forever for accounts that simply don't have one, so
     * callers get null instead of a NullPointerException.
     */
    private XblUserProfile cachedXboxProfile() {
        if (authManager == null) {
            logger.debug("Not signed in yet, so there is no Xbox profile to read");
            return null;
        }
        return authManager.getXboxUserProfile().getCached();
    }

    /**
     * Read the Gamertag off a cached profile without assuming it exists.
     * Never invents a gamertag when the profile or the setting is missing.
     *
     * @param profile The cached Xbox profile, may be null
     * @return The Gamertag, or null when there isn't one
     */
    public static String gamertagOf(XblUserProfile profile) {
        if (profile == null || profile.getSettings() == null) {
            return null;
        }
        return profile.getSettings().get("Gamertag");
    }

    /**
     * Read the XUID off a cached profile without assuming it exists.
     *
     * @param profile The cached Xbox profile, may be null
     * @return The XUID, or null when there isn't one
     */
    public static String xuidOf(XblUserProfile profile) {
        return profile == null ? null : profile.getId();
    }
}