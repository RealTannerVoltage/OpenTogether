package com.rtm516.mcxboxbroadcast.core.exceptions;

/**
 * OpenTable modification: the RTA endpoint rejected our credentials during
 * the HTTP upgrade handshake (HTTP 401). That is an authentication failure,
 * not a network flake, so callers can treat it differently from a dropped
 * socket and skip the pointless retry-with-the-same-token dance.
 */
public class RtaAuthException extends Exception {
    public RtaAuthException(String message) {
        super(message);
    }
}
