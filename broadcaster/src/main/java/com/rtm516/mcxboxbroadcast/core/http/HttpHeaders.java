package com.rtm516.mcxboxbroadcast.core.http;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Minimal API-compatible replacement for java.net.http.HttpHeaders with
 * case-insensitive header lookup.
 */
public final class HttpHeaders {
    private final Map<String, List<String>> headers;
    private final Map<String, List<String>> lowerCase;

    public HttpHeaders(Map<String, List<String>> headers) {
        this.headers = headers != null ? headers : java.util.Collections.emptyMap();
        java.util.Map<String, List<String>> lower = new java.util.LinkedHashMap<>();
        if (headers != null) {
            headers.forEach((key, value) -> {
                if (key != null) {
                    lower.put(key.toLowerCase(Locale.ROOT), value);
                }
            });
        }
        this.lowerCase = lower;
    }

    public Optional<String> firstValue(String name) {
        List<String> values = lowerCase.get(name.toLowerCase(Locale.ROOT));
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(values.get(0));
    }

    public Map<String, List<String>> map() {
        return headers;
    }
}
