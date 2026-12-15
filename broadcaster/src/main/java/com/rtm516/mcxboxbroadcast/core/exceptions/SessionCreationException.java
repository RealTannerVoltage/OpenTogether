package com.rtm516.mcxboxbroadcast.core.exceptions;

public class SessionCreationException extends Exception {
    public SessionCreationException(String message) {
        super(message);
    }

    // OpenTable modification: keep the real cause around so bug reports
    // aren't just a summary of a summary
    public SessionCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}
