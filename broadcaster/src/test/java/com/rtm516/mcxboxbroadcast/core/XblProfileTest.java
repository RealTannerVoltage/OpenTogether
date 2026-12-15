package com.rtm516.mcxboxbroadcast.core;

import net.raphimc.minecraftauth.xbl.model.XblUserProfile;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * An Xbox profile is optional account data: some Microsoft accounts don't
 * have one and the rest don't have one until it finishes loading. These
 * tests pin down that none of that turns into a NullPointerException or
 * a made-up gamertag.
 */
public class XblProfileTest {

    @Test
    public void noProfileAtAllYieldsNoGamertagAndNoXuid() {
        assertNull(AuthManager.gamertagOf(null));
        assertNull(AuthManager.xuidOf(null));
    }

    @Test
    public void validProfileYieldsItsActualGamertagAndXuid() {
        XblUserProfile profile = new XblUserProfile("2535405450298409", Map.of("Gamertag", "BobTheBuilder"));
        assertEquals("BobTheBuilder", AuthManager.gamertagOf(profile));
        assertEquals("2535405450298409", AuthManager.xuidOf(profile));
    }

    @Test
    public void profileWithoutAGamertagSettingDoesNotGetOneInvented() {
        XblUserProfile profile = new XblUserProfile("123", Map.of("AppDisplayName", "Bob"));
        assertNull(AuthManager.gamertagOf(profile));
        assertEquals("123", AuthManager.xuidOf(profile));
    }

    @Test
    public void profileWithNullSettingsYieldsNoGamertag() {
        XblUserProfile profile = new XblUserProfile("123", null);
        assertNull(AuthManager.gamertagOf(profile));
        assertEquals("123", AuthManager.xuidOf(profile));
    }
}
