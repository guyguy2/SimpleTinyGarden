package com.happypuppy.simpletinygarden.presentation.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [AppVersionInfo.formatVersion].
 */
class AppVersionInfoTest {

    @Test
    fun formatVersion_formatsNameAndLongCode() {
        assertEquals("1.2.3 (14)", AppVersionInfo.formatVersion("1.2.3", 14L))
    }

    @Test
    fun formatVersion_fallsBackToDefaultWhenNameNullOrBlank() {
        assertEquals("1.0.0 (7)", AppVersionInfo.formatVersion(null, 7L))
        assertEquals("1.0.0 (7)", AppVersionInfo.formatVersion("   ", 7L))
    }
}
