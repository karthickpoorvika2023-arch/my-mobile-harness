package com.jarves.mh.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InAppBrowserUrlTest {
    @Test
    fun normalizeBrowserInput_handlesEmptyUrlsDomainsLocalhostAndSearch() {
        assertEquals(DEFAULT_BROWSER_HOME_URL, normalizeBrowserInput(""))
        assertEquals(DEFAULT_BROWSER_HOME_URL, normalizeBrowserInput("   "))
        assertEquals("https://example.com/path", normalizeBrowserInput("https://example.com/path"))
        assertEquals("http://example.com", normalizeBrowserInput("http://example.com"))
        assertEquals("http://localhost:3000", normalizeBrowserInput("localhost:3000"))
        assertEquals("http://127.0.0.1:8080/app", normalizeBrowserInput("127.0.0.1:8080/app"))
        assertEquals("https://github.com/techjarves/Mobile-Harness", normalizeBrowserInput("github.com/techjarves/Mobile-Harness"))
        assertEquals(
            "https://www.google.com/search?q=android+compose+webview",
            normalizeBrowserInput("android compose webview"),
        )
    }

    @Test
    fun sanitizeClickableUrl_trimsTrailingPunctuationAndRejectsUnsafeSchemes() {
        assertEquals("https://example.com", sanitizeClickableUrl("https://example.com."))
        assertEquals("https://example.com/docs", sanitizeClickableUrl("https://example.com/docs),"))
        assertEquals(
            "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
            sanitizeClickableUrl("https://en.wikipedia.org/wiki/Kotlin_(programming_language)"),
        )
        assertEquals(
            "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
            sanitizeClickableUrl("https://en.wikipedia.org/wiki/Kotlin_(programming_language))."),
        )
        assertNull(sanitizeClickableUrl("javascript:alert(1)"))
        assertNull(sanitizeClickableUrl("file:///etc/passwd"))
        assertNull(sanitizeClickableUrl("intent://open#Intent;end"))
        assertNull(sanitizeClickableUrl("https://"))
    }

    @Test
    fun findUrlRanges_locatesMultipleUrlsWithoutTrailingPunctuation() {
        val sample = "Check https://example.com/a, and (http://localhost:3000/b)!"
        val urls = findUrlRanges(sample).map { sample.substring(it) }
        assertEquals(listOf("https://example.com/a", "http://localhost:3000/b"), urls)
    }

    @Test
    fun formatChromeLikeUserAgent_stripsWebViewToken() {
        val raw = "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP1A; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.0.0 Mobile Safari/537.36"
        val formatted = formatChromeLikeUserAgent(raw)
        assertEquals(
            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP1A) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.0.0 Mobile Safari/537.36",
            formatted,
        )
    }
}
