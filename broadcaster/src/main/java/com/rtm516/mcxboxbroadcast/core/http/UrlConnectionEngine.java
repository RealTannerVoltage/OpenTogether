package com.rtm516.mcxboxbroadcast.core.http;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Map;

/**
 * Engine backed by HttpURLConnection for platforms without java.net.http,
 * such as Android versions older than 14.
 */
final class UrlConnectionEngine implements HttpEngine {
    @Override
    public <T> HttpResponse<T> send(HttpClient client, HttpRequest request, HttpResponse.BodyHandler<T> handler) throws IOException, InterruptedException {
        URL url = request.uri().toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            connection.setRequestMethod(request.method());
            for (Map.Entry<String, List<String>> header : request.headers().map().entrySet()) {
                for (String value : header.getValue()) {
                    connection.setRequestProperty(header.getKey(), value);
                }
            }
            if (client.connectTimeout() != null) {
                connection.setConnectTimeout((int) client.connectTimeout().toMillis());
            }
            if (request.timeout() != null) {
                connection.setReadTimeout((int) request.timeout().toMillis());
            }
            connection.setInstanceFollowRedirects(client.followRedirects() != HttpClient.Redirect.NEVER);

            HttpRequest.BodyPublisher publisher = request.bodyPublisher();
            byte[] body = publisher != null ? publisher.body() : null;
            boolean hasBody = body != null && body.length > 0;
            if (hasBody || "POST".equals(request.method()) || "PUT".equals(request.method())) {
                connection.setDoOutput(true);
                if (hasBody) {
                    connection.setFixedLengthStreamingMode(body.length);
                    try (OutputStream output = connection.getOutputStream()) {
                        output.write(body);
                    }
                }
            }

            int statusCode = connection.getResponseCode();
            HttpHeaders responseHeaders = new HttpHeaders(connection.getHeaderFields());
            InputStream stream = statusCode >= 400 ? connection.getErrorStream() : connection.getInputStream();
            T bodyResult = handler.read(statusCode, responseHeaders, stream);

            return new HttpResponse<T>() {
                @Override
                public int statusCode() {
                    return statusCode;
                }

                @Override
                public T body() {
                    return bodyResult;
                }

                @Override
                public HttpHeaders headers() {
                    return responseHeaders;
                }
            };
        } finally {
            connection.disconnect();
        }
    }
}
