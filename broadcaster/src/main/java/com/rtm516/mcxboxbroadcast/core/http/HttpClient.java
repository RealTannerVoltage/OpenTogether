package com.rtm516.mcxboxbroadcast.core.http;

import java.io.IOException;
import java.time.Duration;

/**
 * Minimal API-compatible replacement for java.net.http.HttpClient. Uses the
 * real java.net.http implementation when the platform provides it (desktop
 * JVMs, Android 14+), and falls back to a HttpURLConnection-based engine on
 * older Android versions.
 */
public final class HttpClient {
    public enum Version {
        HTTP_1_1,
        HTTP_2,
    }

    public enum Redirect {
        NEVER,
        ALWAYS,
        NORMAL,
    }

    private final Version version;
    private final Redirect followRedirects;
    private final Duration connectTimeout;
    private final HttpEngine engine;

    private HttpClient(Version version, Redirect followRedirects, Duration connectTimeout) {
        this.version = version;
        this.followRedirects = followRedirects;
        this.connectTimeout = connectTimeout;
        this.engine = createEngine(this);
    }

    Version version() {
        return version;
    }

    Redirect followRedirects() {
        return followRedirects;
    }

    Duration connectTimeout() {
        return connectTimeout;
    }

    public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        return engine.send(this, request, handler);
    }

    public static HttpClient newHttpClient() {
        return newBuilder().build();
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public static final class Builder {
        private Version version = Version.HTTP_2;
        private Redirect followRedirects = Redirect.NORMAL;
        private Duration connectTimeout;

        public Builder version(Version version) {
            this.version = version;
            return this;
        }

        public Builder followRedirects(Redirect followRedirects) {
            this.followRedirects = followRedirects;
            return this;
        }

        public Builder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        public HttpClient build() {
            return new HttpClient(version, followRedirects, connectTimeout);
        }
    }

    private static HttpEngine createEngine(HttpClient client) {
        try {
            Class.forName("java.net.http.HttpClient");
            return new JavaNetHttpEngine(client);
        } catch (ClassNotFoundException unavailable) {
            return new UrlConnectionEngine();
        }
    }
}
