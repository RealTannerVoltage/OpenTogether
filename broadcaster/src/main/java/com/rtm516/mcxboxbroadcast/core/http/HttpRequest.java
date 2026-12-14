package com.rtm516.mcxboxbroadcast.core.http;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A minimal, API-compatible replacement for the subset of java.net.http used
 * by the broadcaster, so the same call sites can run both on JVMs that have
 * java.net.http (desktop, Android 14+) and on older Android versions that do
 * not. The backing engine is selected once at runtime; see HttpClient.
 */
public final class HttpRequest {
    private final URI uri;
    private final String method;
    private final Map<String, List<String>> headers;
    private final Duration timeout;
    private final BodyPublisher bodyPublisher;

    private HttpRequest(URI uri, String method, Map<String, List<String>> headers, Duration timeout, BodyPublisher bodyPublisher) {
        this.uri = uri;
        this.method = method;
        this.headers = headers;
        this.timeout = timeout;
        this.bodyPublisher = bodyPublisher;
    }

    public URI uri() {
        return uri;
    }

    public String method() {
        return method;
    }

    public HttpHeaders headers() {
        return new HttpHeaders(headers);
    }

    public Duration timeout() {
        return timeout;
    }

    public BodyPublisher bodyPublisher() {
        return bodyPublisher;
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public interface BodyPublisher {
        /** The request body bytes. Must only be called once per request. */
        byte[] body() throws IOException;
    }

    public static final class BodyPublishers {
        private BodyPublishers() {
        }

        public static BodyPublisher ofString(String body) {
            byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            return () -> bytes;
        }

        public static BodyPublisher noBody() {
            return () -> new byte[0];
        }

        public static BodyPublisher ofFile(Path file) {
            return () -> java.nio.file.Files.readAllBytes(file);
        }
    }

    public static final class Builder {
        private URI uri;
        private String method = "GET";
        private final Map<String, List<String>> headers = new LinkedHashMap<>();
        private Duration timeout;
        private BodyPublisher bodyPublisher = BodyPublishers.noBody();

        public Builder uri(URI uri) {
            this.uri = uri;
            return this;
        }

        public Builder header(String name, String value) {
            headers.computeIfAbsent(name, key -> new ArrayList<>()).add(value);
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder GET() {
            this.method = "GET";
            return this;
        }

        public Builder POST(BodyPublisher bodyPublisher) {
            this.method = "POST";
            this.bodyPublisher = bodyPublisher;
            return this;
        }

        public Builder PUT(BodyPublisher bodyPublisher) {
            this.method = "PUT";
            this.bodyPublisher = bodyPublisher;
            return this;
        }

        public Builder DELETE() {
            this.method = "DELETE";
            this.bodyPublisher = BodyPublishers.noBody();
            return this;
        }

        public HttpRequest build() {
            Map<String, List<String>> immutable = new LinkedHashMap<>();
            headers.forEach((key, value) -> immutable.put(key, Collections.unmodifiableList(value)));
            return new HttpRequest(uri, method, immutable, timeout, bodyPublisher);
        }
    }
}
