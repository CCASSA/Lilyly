package com.lilyly.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivateExportCacheJourneyTest {
    @Test fun unfinishedSelectionsStaySealedAndCleanupKeepsCurrentWork() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val root=File(context.cacheDir,UUID.randomUUID().toString()).apply {mkdirs()}
        val now=System.currentTimeMillis()
        val old=now-3L*24*60*60*1000
        try {
            val original="""{"title":"Private draft sample","entries":"Only a test fixture"}"""
            val sealing=SecurePreferences(context)
            val active=File(root,"reading-selection-11.json").apply {writeText(sealing.sealExportSelection(original))}
            val previous=File(root,"reading-selection-22.json").apply {writeText("Plaintext from an older fixture");assertTrue(setLastModified(old))}
            val pdf=File(root,"reading-copy-33.pdf").apply {writeText("Previous temporary export");assertTrue(setLastModified(old))}
            val unrelated=File(root,"other-44.pdf").apply {writeText("Keep this unrelated file");assertTrue(setLastModified(old))}
            val oldFolder=File(root,"restore-${UUID.randomUUID()}").apply {mkdirs()}
            File(oldFolder,"content").apply {mkdirs()}.resolve("records.json").writeText("Previous temporary restore")
            assertTrue(oldFolder.setLastModified(old))
            val recentFolder=File(root,"backup-${UUID.randomUUID()}").apply {mkdirs()}
            val recentArchive=File(recentFolder,"archive.zip").apply {writeText("Current temporary backup")}

            assertFalse(active.readText().contains("Private draft sample"))
            assertEquals(original,SecurePreferences(context).openExportSelection(active.readText()))
            clearStaleExportCache(root,now)
            assertFalse(previous.exists())
            assertFalse(pdf.exists())
            assertFalse(oldFolder.exists())
            assertTrue(active.isFile)
            assertTrue(recentArchive.isFile)
            assertEquals("Keep this unrelated file",unrelated.readText())
        } finally { root.deleteRecursively() }
    }
}
