package io.github.realtannervoltage.shared.node

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

/**
 * The Open in browser shortcut has to use the otc parameter (the page
 * ignores code) and deliver the code the user saw, byte for byte. The
 * manual entry flow shows that same code, so anything that mangles it
 * breaks both paths at once.
 */
class MicrosoftDeviceSignInUrlTest {

    @Test
    fun `uses otc on the microsoft link page`() {
        assertEquals(
            "https://www.microsoft.com/link?otc=A1B2C3D4E",
            microsoftDeviceSignInUrl("A1B2C3D4E"),
        )
    }

    @Test
    fun `does not use the ignored code parameter`() {
        val url = microsoftDeviceSignInUrl("A1B2C3D4E")
        assertFalse(url.contains("?code="))
        assertFalse(url.contains("&code="))
    }

    @Test
    fun `the code survives the trip through the url unchanged`() {
        for (code in listOf("A1B2C3D4E", "123456789", "ABCDEFGHJ", "A1B2C D4EF")) {
            val url = microsoftDeviceSignInUrl(code)
            assertTrue(url.startsWith("https://www.microsoft.com/link?otc="))
            assertEquals(code, URLDecoder.decode(url.substringAfter("otc="), Charsets.UTF_8))
        }
    }

    @Test
    fun `spaces and reserved characters are encoded not smuggled through`() {
        val url = microsoftDeviceSignInUrl("A1 2&3")
        assertFalse(url.contains(" "))
        assertEquals("A1+2%263", url.substringAfter("otc="))
    }

    @Test
    fun `manual entry stays intact because the url carries nothing but the prefilled code`() {
        val url = microsoftDeviceSignInUrl("A1B2C3D4E")
        assertEquals(1, url.split("&").size)
        assertTrue(url.substringAfter("?").startsWith("otc="))
    }
}
