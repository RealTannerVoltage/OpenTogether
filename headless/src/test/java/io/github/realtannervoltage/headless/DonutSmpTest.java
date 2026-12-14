package io.github.realtannervoltage.headless;

import com.rtm516.mcxboxbroadcast.core.BuildData;
import com.rtm516.mcxboxbroadcast.core.Constants;
import com.rtm516.mcxboxbroadcast.core.ping.PingUtil;
import org.cloudburstmc.netty.channel.nethernet.signaling.PongData;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Headless smoke test for the broadcaster pipeline, using DonutSMP as the
 * live target. No Microsoft sign-in happens here (a machine can't click the
 * device-code link), so this covers everything up to the front door:
 * DNS, nethernet signaling, and parsing a real server's pong.
 */
public class DonutSmpTest {
    private static final String HOST = "donutsmp.net";
    private static final int PORT = 19132;

    @Test
    public void donutSmpAnswersTheProbe() throws Exception {
        InetSocketAddress address = new InetSocketAddress(HOST, PORT);
        Assume.assumeFalse("DNS could not resolve " + HOST + ", probably offline", address.isUnresolved());

        PongData pong = PingUtil.ping(address, 15, TimeUnit.SECONDS)
            .get(20, TimeUnit.SECONDS);

        assertNotNull("probe returned no pong data", pong);
        assertTrue("player count should not be negative", pong.playerCount() >= 0);
        assertTrue("max players should be positive", pong.maxPlayerCount() > 0);
        // DonutSMP is popular enough that an empty server means we read junk
        assertTrue("DonutSMP with zero players? Suspicious.", pong.playerCount() > 0);

        System.out.println("DonutSMP says hi: \"" + pong.levelName() + "\" world, "
            + pong.playerCount() + "/" + pong.maxPlayerCount() + " players");
    }

    @Test
    public void coreConstantsStillConstants() {
        // The vendored core must initialize its Gson and signaling config
        // without anything Android-specific sneaking in.
        assertNotNull("core Gson failed to initialize", Constants.GSON);
        assertNotNull("nethernet signaling settings failed to initialize", Constants.HTTP_SIGNALING);
        assertEquals("https://github.com/MCXboxBroadcast/Broadcaster", BuildData.REPOSITORY);
    }
}
