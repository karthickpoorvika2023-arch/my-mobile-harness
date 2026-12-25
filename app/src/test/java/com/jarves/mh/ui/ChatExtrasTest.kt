package com.jarves.mh.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatExtrasTest {
    @Test
    fun normalizeSavedFolderName_trimsCollapsesWhitespaceAndCapsLength() {
        assertNull(normalizeSavedFolderName(""))
        assertNull(normalizeSavedFolderName("   \t  "))
        assertEquals("Bug Fixes", normalizeSavedFolderName("  Bug   Fixes  "))
        val longName = "A".repeat(60)
        assertEquals(40, normalizeSavedFolderName(longName)?.length)
    }

    @Test
    fun mergeSavedFolders_deduplicatesCaseInsensitivelyAndPreservesOrder() {
        val initial = listOf("Ideas", "Bugs")
        assertEquals(listOf("Ideas", "Bugs"), mergeSavedFolders(initial, "ideas"))
        assertEquals(listOf("Ideas", "Bugs"), mergeSavedFolders(initial, "   "))
        assertEquals(listOf("Ideas", "Bugs", "Docs"), mergeSavedFolders(initial, "  Docs "))
    }

    @Test
    fun formatRecordingDuration_formatsMinutesAndSeconds() {
        assertEquals("00:00", formatRecordingDuration(-3))
        assertEquals("00:05", formatRecordingDuration(5))
        assertEquals("01:09", formatRecordingDuration(69))
        assertEquals("12:34", formatRecordingDuration(754))
        assertEquals("1:01:05", formatRecordingDuration(3_665))
        assertEquals("12:00:00", formatRecordingDuration(43_200))
    }

    @Test
    fun formatPlaybackDuration_formatsMillisSafely() {
        assertEquals("00:00", formatPlaybackDuration(-500))
        assertEquals("00:00", formatPlaybackDuration(0))
        assertEquals("00:07", formatPlaybackDuration(7_900))
        assertEquals("01:23", formatPlaybackDuration(83_400))
    }
}
