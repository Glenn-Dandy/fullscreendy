package de.kewl.fullscreendy.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostOfTest {
    @Test
    fun host() {
        assertEquals("192.168.1.10", hostOf("http://192.168.1.10:8083/fhem/floorplan/Wohnung"))
        assertEquals("fhem.local", hostOf(" https://user:pw@FHEM.local/fhem?room=a|b "))
        assertEquals("192.168.1.10", hostOf("192.168.1.10:8083/fhem"))
        assertEquals("[fe80::1]", hostOf("http://[fe80::1]:8083/"))
        assertEquals("evil.example", hostOf("http://evil.example/@fhem.local"))
    }

    @Test
    fun loginOnlyForOwnHost() {
        val auth = DashboardAuth(host = "fhem.local", user = "u", pass = "p")
        assertTrue(auth.appliesTo("FHEM.local"))
        assertFalse(auth.appliesTo("evil.example"))
        assertFalse(auth.appliesTo(null))
        assertFalse(DashboardAuth(user = "u").appliesTo("fhem.local"))
    }
}
