package com.rtm516.mcxboxbroadcast.core.notifications;

import com.rtm516.mcxboxbroadcast.core.Logger;
import com.rtm516.mcxboxbroadcast.core.configs.CoreConfig;

import java.io.IOException;
import java.net.URI;
import com.rtm516.mcxboxbroadcast.core.http.HttpClient;
import com.rtm516.mcxboxbroadcast.core.http.HttpRequest;
import com.rtm516.mcxboxbroadcast.core.http.HttpResponse;

public class SlackNotificationManager extends BaseNotificationManager {
    public SlackNotificationManager(Logger logger, CoreConfig.NotificationConfig config) {
        super(logger, config);
    }

    public void sendNotification(String message) {
        if (!config.enabled()) {
            return;
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.webhookUrl()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"text\": \"" + message.replace("\n", "\\n") + "\"}"))
                .build();

        // TODO When moving to Java 21 use try-with-resources
        HttpClient httpClient = HttpClient.newHttpClient();
        try {
            httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (IOException | InterruptedException e) {
            logger.error(String.format("Failed to send a slack notification: %s", message), e);
        }
    }
}
