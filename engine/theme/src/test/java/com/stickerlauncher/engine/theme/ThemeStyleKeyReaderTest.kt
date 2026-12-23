package com.stickerlauncher.engine.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThemeStyleKeyReaderTest {
    @Test fun readsSupportedStyleKey() {
        assertEquals("scrapbook", ThemeStyleKeyReader.read("{\"styleKey\":\"scrapbook\"}"))
    }
    @Test fun rejectsUnknownStyleKey() {
        assertNull(ThemeStyleKeyReader.read("{\"styleKey\":\"custom-code\"}"))
    }
    @Test fun rejectsOversizedStylesDocument() {
        assertNull(ThemeStyleKeyReader.read(" ".repeat(256 * 1024 + 1)))
    }
}
