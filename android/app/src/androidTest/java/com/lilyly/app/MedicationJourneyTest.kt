package com.lilyly.app
import android.app.NotificationManager
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
@RunWith(AndroidJUnit4::class)
class MedicationJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun correctScheduledEntryWithoutDuplicatingItAndKeepRefillCount() {
        lateinit var store:AppStore
        rule.runOnUiThread {
            store=AppStore(rule.activity)
            store.addMedication(Medication(id="medication-fixture",name="Test cabinet entry",time="08:00",remaining=4,refillAt=5))
            rule.activity.setContent {LilylyApp(store,openMedication=true)}
        }
        rule.onNodeWithTag("medication-cabinet").performScrollToNode(hasText("08:00 · Not recorded"))
        rule.onNodeWithText("08:00 · Not recorded").performClick()
        rule.onNodeWithText("Skipped").performClick()
        rule.onNodeWithText("Save entry").performClick()
        rule.onNodeWithText("08:00 · Skipped").performClick()
        rule.onNodeWithText("Taken").performClick()
        rule.onNodeWithText("Save entry").performClick()
        rule.runOnUiThread {
            val loaded=AppStore(rule.activity)
            val logs=loaded.medicationLogs.filter {it.medicationId=="medication-fixture" && it.scheduledFor==LocalDate.now().atTime(8,0).toString()}
            assertEquals(1,logs.size);assertEquals("Taken",logs.single().status)
            assertEquals(4,loaded.medications.first {it.id=="medication-fixture"}.remaining)
        }
        rule.onNodeWithText("Record your care").assertDoesNotExist()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(rule.activity.filesDir,"medication.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
    }
    @Test fun changingScheduleWeekdaysKeepsExistingDoseHistory() {
        val today = LocalDate.now()
        val at = today.atTime(7, 37).toString()
        rule.runOnUiThread {
            val store = AppStore(rule.activity)
            val med = Medication(id="weekday-fixture",name="Weekday test entry",time="07:37,09:41")
            store.addMedication(med)
            store.addMedicationLog(MedicationLog(medicationId=med.id,scheduledFor=at,status="Taken"))
            rule.activity.setContent { LilylyTheme(true) { MedicationTab(store) } }
        }
        val cabinet = rule.onNodeWithTag("medication-cabinet")
        cabinet.performScrollToNode(hasText("Weekday test entry"))
        // Identify the edit action within this medication rather than another fixture's card.
        rule.onNodeWithTag("edit-medication-weekday-fixture").performClick()
        rule.onNodeWithText("Schedule days · Every day").performScrollTo().performClick()
        val weekday = today.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
        rule.onNodeWithText(weekday).performScrollTo().performClick()
        rule.onNodeWithText("Save medication").performClick()
        cabinet.performScrollToNode(hasText("07:37 · Taken"))
        rule.onNodeWithText("07:37 · Taken").assertIsDisplayed()
        rule.onNodeWithText("09:41 · Not recorded").assertDoesNotExist()
        rule.runOnIdle {
            val store = AppStore(rule.activity)
            assertFalse(today.dayOfWeek.value in store.medications.single { it.id == "weekday-fixture" }.scheduleDays)
            assertEquals("Taken",store.medicationLogs.single {it.medicationId=="weekday-fixture" && it.scheduledFor==at}.status)
        }
    }
    @Test fun endingAndReopeningDateRangeKeepsEarlierDoseLogs() {
        val today = LocalDate.now()
        val at = today.atTime(6, 19).toString()
        val end = today.minusDays(1)
        val med = Medication(id="dated-fixture",name="Date range fixture",time="06:19,13:24",scheduleEnd=end.toString())
        rule.runOnUiThread {
            val store = AppStore(rule.activity)
            store.addMedication(med)
            store.addMedicationLog(MedicationLog(medicationId=med.id,scheduledFor=at,status="Taken",notes="Keep my notes"))
            rule.activity.setContent { LilylyTheme(true) { MedicationTab(store) } }
        }
        val cabinet = rule.onNodeWithTag("medication-cabinet")
        cabinet.performScrollToNode(hasText("Outside the saved schedule dates."))
        rule.onNodeWithText("06:19 · Taken").assertIsDisplayed()
        rule.onNodeWithText("13:24 · Not recorded").assertDoesNotExist()
        rule.onNodeWithTag("edit-medication-dated-fixture").performClick()
        rule.onNodeWithText("Clear end date").performScrollTo().performClick()
        rule.onNodeWithTag("medication-start-date").performScrollTo().performClick()
        // Select the initial value (today) in the Android date picker.
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val positive = { automation.rootInActiveWindow?.findAccessibilityNodeInfosByViewId("android:id/button1")?.firstOrNull() }
        val previousFlags = automation.serviceInfo.flags
        try {
            automation.serviceInfo = automation.serviceInfo.apply {
                flags = flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            }
            rule.waitUntil(5000) { positive() != null }
            assertTrue(positive()!!.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))
        } finally {
            automation.serviceInfo = automation.serviceInfo.apply { flags = previousFlags }
        }
        rule.onNodeWithText("Clear start date").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Save medication").performClick()
        cabinet.performScrollToNode(hasText("13:24 · Not recorded"))
        rule.onNodeWithText("13:24 · Not recorded").assertIsDisplayed()
        rule.runOnIdle {
            val loaded = AppStore(rule.activity)
            val saved = loaded.medications.single { it.id == med.id }
            assertEquals("",saved.scheduleEnd)
            assertEquals(today.toString(),saved.scheduleStart)
            assertEquals("Keep my notes",loaded.medicationLogs.single { it.medicationId == med.id && it.scheduledFor == at }.notes)
        }
    }
    @Test fun userSetIntervalShowsOnlyItsDatesAndKeepsPriorHistory() {
        val today = LocalDate.now()
        val med = Medication(id="interval-fixture",name="Interval fixture",time="05:26,11:39",scheduleStart=today.minusDays(3).toString())
        val prior = MedicationLog(medicationId=med.id,scheduledFor=today.atTime(5,26).toString(),status="Taken",notes="Keep this entry")
        rule.runOnUiThread {
            val store = AppStore(rule.activity)
            store.addMedication(med)
            store.addMedicationLog(prior)
            rule.activity.setContent { LilylyTheme(true) { MedicationTab(store) } }
        }
        val cabinet = rule.onNodeWithTag("medication-cabinet")
        cabinet.performScrollToNode(hasText("Interval fixture"))
        rule.onNodeWithTag("edit-medication-interval-fixture").performClick()
        rule.onNodeWithText("Every few days").performScrollTo().performClick()
        rule.onNodeWithText("Save medication").assertIsNotEnabled()
        val interval = rule.onNodeWithText("Number of days between repeats")
        interval.performScrollTo().performTextInput("2")
        interval.performImeAction()
        rule.onNodeWithText("Save medication").assertIsEnabled().performClick()
        cabinet.performScrollToNode(hasText("05:26 · Taken"))
        rule.onNodeWithText("05:26 · Taken").assertIsDisplayed()
        rule.onNodeWithText("11:39 · Not recorded").assertDoesNotExist()
        rule.runOnIdle {
            val store = AppStore(rule.activity)
            val saved = store.medications.single { it.id == med.id }
            assertEquals("2",saved.repeatIntervalDays)
            assertEquals(med.scheduleStart,saved.scheduleStart)
            assertEquals(prior,store.medicationLogs.single { it.medicationId == med.id })
        }
    }
    @Test fun reminderPostsPrivateGenericNotificationWithoutLoggingADose() {
        val context=rule.activity
        val automation=InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.executeShellCommand("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS").use {android.os.ParcelFileDescriptor.AutoCloseInputStream(it).readBytes()}
        val store=AppStore(context)
        val before=store.medicationLogs.size
        val at=LocalDate.now().atTime(8,0)
        store.addMedication(Medication(id="notification-fixture",name="Private fixture name",dose="private dose",time="08:00",reminders=true))
        try {
            MedicationReminderReceiver().onReceive(context,Intent("com.lilyly.MEDICATION").putExtra("scheduled",at.toString()))
            val manager=context.getSystemService(NotificationManager::class.java)
            rule.waitUntil(5000) {manager.activeNotifications.any {it.id==410}}
            val notification=manager.activeNotifications.single {it.id==410}.notification
            assertEquals("A moment for your care",notification.extras.getString("android.title"))
            assertFalse(notification.extras.toString().contains("Private fixture name"))
            assertEquals(before,AppStore(context).medicationLogs.size)
        } finally {
            store.addMedication(store.medications.first {it.id=="notification-fixture"}.copy(active=false))
            context.getSystemService(NotificationManager::class.java).cancel(410)
        }
    }
}
