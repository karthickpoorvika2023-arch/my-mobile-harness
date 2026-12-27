package com.jarves.mh.runtime

import com.jarves.mh.data.AppPreferences
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AntigravityMultiAccountTest {
    @Test
    fun `default account uses existing rootfs directory with no extra bind`() {
        val tempRoot = Files.createTempDirectory("agy-accounts-test").toFile()
        try {
            val defaultDir = antigravityProfileDir(tempRoot, AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID)
            assertEquals(File(tempRoot, "runtime/ubuntu/root/.gemini/antigravity-cli"), defaultDir)
            assertTrue(antigravityProfileBinds(tempRoot, AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID).isEmpty())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `added accounts get isolated sibling directories bind mounted to agy cli path`() {
        val tempRoot = Files.createTempDirectory("agy-accounts-test").toFile()
        try {
            val dirA = antigravityProfileDir(tempRoot, "acc-1111aaaa")
            val dirB = antigravityProfileDir(tempRoot, "acc-2222bbbb")
            assertNotEquals(dirA, dirB)
            assertNotEquals(dirA, antigravityProfileDir(tempRoot, AppPreferences.DEFAULT_ANTIGRAVITY_ACCOUNT_ID))

            val bindsA = antigravityProfileBinds(tempRoot, "acc-1111aaaa")
            assertEquals(1, bindsA.size)
            assertEquals(dirA, bindsA[0].first)
            assertEquals("/root/.gemini/antigravity-cli", bindsA[0].second)
            assertTrue(dirA.isDirectory)
            assertTrue(File(tempRoot, "runtime/ubuntu/root/.gemini/antigravity-cli").isDirectory)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `account id sanitization strips path traversal and blank falls back to default`() {
        assertEquals("default", sanitizeAntigravityAccountId(""))
        assertEquals("default", sanitizeAntigravityAccountId("   "))
        assertEquals("default", sanitizeAntigravityAccountId("../.."))
        assertEquals("acc-abc123", sanitizeAntigravityAccountId("../ACC-abc123/"))
    }
}
