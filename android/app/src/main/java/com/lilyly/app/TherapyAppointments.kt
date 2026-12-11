package com.lilyly.app

import android.content.Intent
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

internal fun appointmentDate(note: TherapyNote): LocalDate? =
    runCatching { LocalDate.parse(note.nextAppointment) }.getOrNull()

internal fun appointmentTime(note: TherapyNote): LocalTime? =
    runCatching { LocalTime.parse(note.nextAppointmentTime) }.getOrNull()

internal fun appointmentDisplay(note: TherapyNote): String =
    listOfNotNull(appointmentDate(note)?.toString() ?: note.nextAppointment, appointmentTime(note)?.toString()).joinToString(" · ")

internal fun nextTherapyAppointment(notes: List<TherapyNote>, today: LocalDate = LocalDate.now()): TherapyNote? =
    notes.mapNotNull { note -> appointmentDate(note)?.takeUnless { it.isBefore(today) }?.let { it to note } }
        .minWithOrNull(compareBy({it.first}, {appointmentTime(it.second) ?: LocalTime.MAX}))?.second

// Only a neutral draft in the user's calendar app. Never pass notes, contacts, or a session title.
internal fun therapyCalendarDraft(note: TherapyNote, zone: ZoneId = ZoneId.systemDefault()): Intent? {
    val date = appointmentDate(note) ?: return null
    val time = appointmentTime(note)
    val begin = if (time == null) date.atStartOfDay(ZoneOffset.UTC) else date.atTime(time).atZone(zone)
    val end = if (time == null) begin.plusDays(1) else begin.plusHours(1)
    return Intent(Intent.ACTION_INSERT, Events.CONTENT_URI).apply {
        putExtra(Events.TITLE, "Appointment")
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin.toInstant().toEpochMilli())
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.toInstant().toEpochMilli())
        putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, time == null)
    }
}
