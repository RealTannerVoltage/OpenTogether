package com.rtm516.mcxboxbroadcast.core.http;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Minimal API-compatible replacement for java.net.http.HttpResponse.
 * Only the body handler kinds actually used by the broadcaster are supported.
 */
public interface HttpResponse<T> {
    int statusCode();

    T body();

    HttpHeaders headers();

    enum BodyKind {
        STRING,
        BYTE_ARRAY,
        DISCARDING,
    }

    interface BodyHandler<T> {
        BodyKind kind();

        @SuppressWarnings("unchecked")
        default T read(int statusCode, HttpHeaders headers, InputStream stream) throws IOException {
            if (kind() == BodyKind.DISCARDING) {
                if (stream != null) {
                    stream.readAllBytes();
                    stream.close();
                }
                return null;
            }
            byte[] bytes = stream != null ? stream.readAllBytes() : new byte[0];
            if (stream != null) {
                stream.close();
            }
            if (kind() == BodyKind.STRING) {
                return (T) new String(bytes, StandardCharsets.UTF_8);
            }
            return (T) bytes;
        }
    }

    final class BodyHandlers {
        private BodyHandlers() {
        }

        public static BodyHandler<String> ofString() {
            return new BodyHandler<String>() {
                @Override
                public BodyKind kind() {
                    return BodyKind.STRING;
                }
            };
        }

        public static BodyHandler<byte[]> ofByteArray() {
            return new BodyHandler<byte[]>() {
                @Override
                public BodyKind kind() {
                    return BodyKind.BYTE_ARRAY;
                }
            };
        }

        public static BodyHandler<Void> discarding() {
            return new BodyHandler<Void>() {
                @Override
                public BodyKind kind() {
                    return BodyKind.DISCARDING;
                }
            };
        }
    }
}
