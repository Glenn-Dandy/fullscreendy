package de.kewl.fullscreendy.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test
    fun versionFromTagOrApkName() {
        assertEquals("0.4.12", UpdateChecker.versionOf("v0.4.12", listOf("FullScreendy-0.4.12-release.apk")))
        assertEquals("0.4.13-dev.2", UpdateChecker.versionOf("dev-build", listOf("FullScreendy-0.4.13-dev.2.apk")))
        assertNull(UpdateChecker.versionOf("dev-build", emptyList()))
    }

    @Test
    fun ordering() {
        assertTrue(UpdateChecker.isNewer("0.4.13-dev.10", "0.4.13-dev.9"))
        assertTrue(UpdateChecker.isNewer("0.4.13", "0.4.13-dev.10"))
        assertTrue(UpdateChecker.isNewer("0.4.13-dev.1", "0.4.12"))
        assertFalse(UpdateChecker.isNewer("0.4.13", "0.4.13"))
        assertFalse(UpdateChecker.isNewer("0.4.13-dev.3", "0.4.13"))
    }
}
