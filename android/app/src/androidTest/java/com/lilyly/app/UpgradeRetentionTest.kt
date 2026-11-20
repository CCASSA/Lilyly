package com.lilyly.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import android.net.Uri
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*

/** CI runs seed against 0.32, installs 0.33 with adb install -r, then runs verify.
 * No real personal data is used. The old APK supplies AppStore and the old keystore. */
class UpgradeRetentionTest {
    @Test fun seed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AppStore(context)
        store.upsertCycle(CycleLog(id = "upgrade-cycle", date = "2026-10-15", period = true, flow = "Heavy", notes = "Before upgrade", selections = setOf("Sciatic pain", "My custom symptom")))
        store.addMentalCheckIn(MentalCheckIn(id = "upgrade-mind", notes = "Original mental note", feelings = setOf("Calm", "My custom feeling"), detailedRatings = false))
        store.updateMentalProfile("""{"diagnosed":"Existing diagnosis","exploring":"My question","notes":"Keep separate"}""")
        BackupFiles(context).export(store.backupSnapshot(), Uri.fromFile(File(context.filesDir, "upgrade-backup.lilyly")), "Synthetic-test-password".toCharArray())
    }
    @Test fun restoreBackup() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val files = BackupFiles(context)
        val prepared = files.prepare(Uri.fromFile(File(context.filesDir, "upgrade-backup.lilyly")), "Synthetic-test-password".toCharArray())
        try {
            files.installAssets(prepared)
            AppStore(context).restoreSnapshot(prepared.records)
            verify()
        } finally { prepared.discard() }
    }
    @Test fun verify() {
        val store = AppStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val log = store.cycleLogs.single { it.id == "upgrade-cycle" }
        assertEquals("Before upgrade", log.notes)
        assertEquals("Heavy", log.flow)
        assertTrue(log.period)
        assertEquals(setOf("Sciatic pain", "My custom symptom"), log.selections)
        val mind = store.mentalCheckIns.single { it.id == "upgrade-mind" }
        assertEquals("Original mental note", mind.notes)
        assertEquals(setOf("Calm", "My custom feeling"), mind.feelings)
        assertFalse(mind.detailedRatings)
        assertTrue(store.mentalProfile.contains("Existing diagnosis"))
        assertTrue(store.mentalProfile.contains("My question"))
    }
}
