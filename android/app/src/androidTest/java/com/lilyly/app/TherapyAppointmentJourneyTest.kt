package com.lilyly.app

import android.content.Intent
import android.provider.CalendarContract
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class TherapyAppointmentJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun upcomingAppointmentStaysPrivateUntilNeutralCalendarHandoff() {
        val tomorrow = LocalDate.now().plusDays(1)
        val note = TherapyNote(
            id="plan-private-fixture", title="Private session title", before="Private text",
            nextAppointment=tomorrow.toString(), nextAppointmentTime="11:20"
        )
        var old = "[]"
        try {
            rule.runOnUiThread {
                val secure = SecurePreferences(rule.activity)
                old=secure.snapshot()["therapy"] ?: "[]"
                secure.writeBatch(mapOf("therapy" to "[]"))
                val store = AppStore(rule.activity)
                store.addTherapyNote(note.copy(id="older-appointment", nextAppointment=tomorrow.minusDays(2).toString()))
                store.addTherapyNote(note.copy(id="later-appointment", nextAppointmentTime="15:00"))
                store.addTherapyNote(note)
                rule.activity.setContent { MaterialTheme { TherapyTab(store) {} } }
            }
            rule.onNodeWithTag("therapy-room").performScrollToNode(hasText("Open calendar draft"))
            rule.onNodeWithText("Upcoming appointment").assertExists()
            rule.onNodeWithText("$tomorrow · 11:20").assertExists()
            rule.onNodeWithText("Open calendar draft").performClick()
            rule.onNodeWithText("Open a calendar draft?").assertIsDisplayed()
            rule.onNodeWithText("Keep in Lilyly").performClick()
            rule.onNodeWithText("Open a calendar draft?").assertDoesNotExist()
            rule.runOnUiThread {
                val saved = AppStore(rule.activity).therapyNotes.single { it.id == note.id }
                assertEquals(note, saved)
            }
            val zone = ZoneId.of("Africa/Windhoek")
            val intent = checkNotNull(therapyCalendarDraft(note, zone))
            assertEquals(Intent.ACTION_INSERT, intent.action)
            assertEquals(CalendarContract.Events.CONTENT_URI, intent.data)
            assertEquals(setOf(CalendarContract.Events.TITLE, CalendarContract.EXTRA_EVENT_BEGIN_TIME,
                CalendarContract.EXTRA_EVENT_END_TIME, CalendarContract.EXTRA_EVENT_ALL_DAY), intent.extras!!.keySet())
            assertEquals("Appointment", intent.getStringExtra(CalendarContract.Events.TITLE))
            assertEquals(tomorrow.atTime(LocalTime.of(11,20)).atZone(zone).toInstant().toEpochMilli(),
                intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,-1))
            val dateOnly = TherapyNote.fromJson(JSONObject("""{"id":"legacy","nextAppointment":"$tomorrow"}"""))
            assertEquals("", dateOnly.nextAppointmentTime)
            val allDay = checkNotNull(therapyCalendarDraft(dateOnly, zone))
            assertTrue(allDay.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY,false))
            assertEquals(24L * 60L * 60L * 1000L, allDay.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME,-1) -
                allDay.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,-1))
        } finally {
            rule.runOnUiThread { SecurePreferences(rule.activity).writeBatch(mapOf("therapy" to old)) }
        }
    }
}
