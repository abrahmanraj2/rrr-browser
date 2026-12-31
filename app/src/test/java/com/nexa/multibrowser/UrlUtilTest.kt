package com.nexa.multibrowser

import com.nexa.multibrowser.core.browser.UrlUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilTest {
    @Test fun `bare domain becomes https`() {
        assertEquals("https://example.com", UrlUtil.normalizeUrl("example.com"))
    }

    @Test fun `search text becomes encoded search`() {
        assertEquals("https://www.google.com/search?q=Nexa+Multi", UrlUtil.normalizeUrl("Nexa Multi"))
    }

    @Test fun `only web urls are accepted for cookie operations`() {
        assertTrue(UrlUtil.isWebUrl("https://example.com/path"))
        assertFalse(UrlUtil.isWebUrl("file:///tmp/private"))
        assertFalse(UrlUtil.isWebUrl("not a url"))
    }
}
