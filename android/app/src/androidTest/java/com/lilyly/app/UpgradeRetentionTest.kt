package com.lilyly.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import android.net.Uri
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.json.JSONObject

/** CI seeds against 0.32, installs the current APK in place, and verifies retention.
 * Seed through the stable JSON decoders so new constructor parameters in the current APK
 * cannot change the method signatures used by the old app's fixture. */
class UpgradeRetentionTest {
    @Test fun seed() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = AppStore(context)
        store.upsertCycle(CycleLog.fromJson(JSONObject("""{"id":"upgrade-cycle","date":"2026-10-15","period":true,"flow":"Heavy","notes":"Before upgrade","selections":["Sciatic pain","My custom symptom"]}""")))
        store.addMentalCheckIn(MentalCheckIn.fromJson(JSONObject("""{"id":"upgrade-mind","notes":"Original mental note","feelings":["Calm","My custom feeling"],"detailedRatings":false}""")))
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
        assertEquals(CycleContraception.NOT_RECORDED, log.contraceptionOnDate)
        assertEquals(setOf("Sciatic pain", "My custom symptom"), log.selections)
        val mind = store.mentalCheckIns.single { it.id == "upgrade-mind" }
        assertEquals("Original mental note", mind.notes)
        assertEquals(setOf("Calm", "My custom feeling"), mind.feelings)
        assertFalse(mind.detailedRatings)
        assertTrue(store.mentalProfile.contains("Existing diagnosis"))
        assertTrue(store.mentalProfile.contains("My question"))
    }
}
