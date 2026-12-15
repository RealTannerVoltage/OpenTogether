package com.rtm516.mcxboxbroadcast.core;

import com.rtm516.mcxboxbroadcast.core.exceptions.RtaAuthException;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The RTA endpoint answers an HTTP 401 on the websocket upgrade when the
 * Xbox token is missing, stale or revoked. java-websocket surfaces that as
 * close code 1002 with the status line in the reason, and the classifier
 * here has to turn exactly that into an auth failure, and nothing else.
 */
public class RtaAuthDetectionTest {

    private static final String FORTY_ONE_REASON = "Invalid status code received: 401 Status line: HTTP/1.1 401 Unauthorized";

    @Test
    public void handshakeRejectedWith401IsAnAuthFailure() {
        RtaAuthException e = RtaWebsocketClient.authRejectionFor(1002, FORTY_ONE_REASON);
        assertNotNull(e);
        assertTrue(e.getMessage().contains("401"));
        assertTrue(e.getMessage().contains("RTA authentication was rejected"));
    }

    @Test
    public void networkInterruptionIsNotAnAuthFailure() {
        assertNull(RtaWebsocketClient.authRejectionFor(1006, ""));
        assertNull(RtaWebsocketClient.authRejectionFor(1006, null));
    }

    @Test
    public void missingCredentialsCutTheHandshakeWithoutAReason() {
        assertNull(RtaWebsocketClient.authRejectionFor(1002, null));
        assertNull(RtaWebsocketClient.authRejectionFor(1002, ""));
    }

    @Test
    public void normalAndOtherClosesAreNotAuthFailures() {
        assertNull(RtaWebsocketClient.authRejectionFor(1000, "Normal close"));
        assertNull(RtaWebsocketClient.authRejectionFor(1011, "Internal server error"));
    }

    @Test
    public void authFailureMessageCarriesNoCredentials() {
        RtaAuthException e = RtaWebsocketClient.authRejectionFor(1002, FORTY_ONE_REASON);
        assertNotNull(e);
        String message = e.getMessage();
        assertFalse(message.contains("XBL3.0"));
        assertFalse(message.contains("Authorization"));
        assertFalse(message.contains("token="));
    }
}
