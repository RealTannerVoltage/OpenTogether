package com.rtm516.mcxboxbroadcast.core.http;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Engine that delegates to the real java.net.http.HttpClient. Only loaded on
 * platforms that actually provide java.net.http; the class must not be
 * touched otherwise or it will fail to link.
 */
final class JavaNetHttpEngine implements HttpEngine {
    private final java.net.http.HttpClient client;

    JavaNetHttpEngine(HttpClient shim) {
        java.net.http.HttpClient.Builder builder = java.net.http.HttpClient.newBuilder()
            .version(mapVersion(shim.version()))
            .followRedirects(mapRedirects(shim.followRedirects()));
        if (shim.connectTimeout() != null) {
            builder.connectTimeout(shim.connectTimeout());
        }
        this.client = builder.build();
    }

    @Override
    public <T> HttpResponse<T> send(HttpClient client, HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        java.net.http.HttpRequest.Builder builder = java.net.http.HttpRequest.newBuilder()
            .uri(request.uri())
            .method(request.method(), mapPublisher(request.bodyPublisher()));
        for (Map.Entry<String, List<String>> header : request.headers().map().entrySet()) {
            for (String value : header.getValue()) {
                builder.header(header.getKey(), value);
            }
        }
        Duration timeout = request.timeout();
        if (timeout != null) {
            builder.timeout(timeout);
        }

        java.net.http.HttpResponse<?> response = this.client.send(builder.build(), mapHandler(handler.kind()));

        return new HttpResponse<T>() {
            @Override
            public int statusCode() {
                return response.statusCode();
            }

            @Override
            @SuppressWarnings("unchecked")
            public T body() {
                return (T) response.body();
            }

            @Override
            public HttpHeaders headers() {
                return new HttpHeaders(response.headers().map());
            }
        };
    }

    private static java.net.http.HttpClient.Version mapVersion(HttpClient.Version version) {
        return version == HttpClient.Version.HTTP_1_1
            ? java.net.http.HttpClient.Version.HTTP_1_1
            : java.net.http.HttpClient.Version.HTTP_2;
    }

    private static java.net.http.HttpClient.Redirect mapRedirects(HttpClient.Redirect redirect) {
        switch (redirect) {
            case ALWAYS:
                return java.net.http.HttpClient.Redirect.ALWAYS;
            case NEVER:
                return java.net.http.HttpClient.Redirect.NEVER;
            default:
                return java.net.http.HttpClient.Redirect.NORMAL;
        }
    }

    private static java.net.http.HttpRequest.BodyPublisher mapPublisher(HttpRequest.BodyPublisher publisher) {
        try {
            byte[] body = publisher.body();
            if (body == null || body.length == 0) {
                return java.net.http.HttpRequest.BodyPublishers.noBody();
            }
            return java.net.http.HttpRequest.BodyPublishers.ofByteArray(body);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read request body", e);
        }
    }

    private static java.net.http.HttpResponse.BodyHandler<?> mapHandler(HttpResponse.BodyKind kind) {
        switch (kind) {
            case BYTE_ARRAY:
                return java.net.http.HttpResponse.BodyHandlers.ofByteArray();
            case DISCARDING:
                return java.net.http.HttpResponse.BodyHandlers.discarding();
            default:
                return java.net.http.HttpResponse.BodyHandlers.ofString();
        }
    }
}
