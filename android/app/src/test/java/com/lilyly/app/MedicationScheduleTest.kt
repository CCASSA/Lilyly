package com.lilyly.app
import org.junit.Test
import org.junit.Assert.*
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
class MedicationScheduleTest {
    private val now=LocalDateTime.parse("2026-10-07T09:00")
    @Test fun legacyRecordsKeepScheduleAndDoNotEnableReminders() {
        val med=Medication.fromJson(JSONObject("{\"id\":\"old\",\"name\":\"Original\",\"time\":\"08:00\"}"))
        assertEquals("08:00",med.time);assertFalse(med.reminders);assertEquals(-1,med.remaining);assertEquals(allMedicationDays,med.scheduleDays)
        assertEquals(MedicationDateRange(null,null),MedicationDateRange.from(med))
        assertEquals("",MedicationLog.fromJson(JSONObject("{\"status\":\"Taken\"}")).scheduledFor)
    }
    @Test fun multipleTimesAreValidatedDeduplicatedAndOrdered() {
        assertTrue(validMedicationTimes("20:00, 08:00, 08:00"));assertEquals(2,medicationTimes("20:00,08:00,08:00").size)
        assertFalse(validMedicationTimes("24:00"));assertFalse(validMedicationTimes("08:00,wrong"))
    }
    @Test fun nextReminderSkipsLoggedSlotsAndUsesTomorrow() {
        val med=Medication(id="a",time="08:00,20:00",reminders=true)
        assertEquals(now.withHour(20),nextMedicationReminder(listOf(med),emptyList(),now))
        val log=MedicationLog(medicationId="a",scheduledFor="2026-10-07T20:00",status="Skipped")
        assertEquals(LocalDateTime.parse("2026-10-08T08:00"),nextMedicationReminder(listOf(med),listOf(log),now))
        assertFalse(pendingMedicationReminder(listOf(med),listOf(log),now.withHour(20)))
    }
    @Test fun weeklyRemindersUseOnlyRecordedWeekdaysAndSkipHandledSlots() {
        val monday = Medication(id="weekly", time="08:00", reminders=true, scheduleDays=setOf(1))
        val first = LocalDateTime.parse("2026-10-12T08:00")
        val handled = MedicationLog(medicationId="weekly", scheduledFor=first.toString())
        assertEquals(first, nextMedicationReminder(listOf(monday), emptyList(), now))
        assertEquals(first.plusWeeks(1), nextMedicationReminder(listOf(monday), listOf(handled), now))
        assertTrue(pendingMedicationReminder(listOf(monday), emptyList(),first))
        assertFalse(pendingMedicationReminder(listOf(monday), emptyList(),first.plusDays(1)))
        assertFalse(pendingMedicationReminder(listOf(monday), listOf(handled),first))
        assertNull(nextMedicationReminder(listOf(monday.copy(scheduleDays=emptySet())),emptyList(),now))
        assertEquals(monday, Medication.fromJson(monday.toJson()))
    }
    @Test fun inclusiveDatesLimitSlotsAndSuppressLateNotifications() {
        val med = Medication(id="dated", time="08:00,20:00", reminders=true,
            scheduleStart="2026-11-02", scheduleEnd="2026-11-02", scheduleDays=setOf(1))
        val start = LocalDateTime.parse("2026-11-02T08:00")
        val end = start.withHour(20)
        val logged = MedicationLog(medicationId=med.id, scheduledFor=start.toString())
        assertEquals(start,nextMedicationReminder(listOf(med),emptyList(),now))
        assertEquals(end,nextMedicationReminder(listOf(med),listOf(logged),now))
        assertNull(nextMedicationReminder(listOf(med),listOf(logged),end))
        assertFalse(pendingMedicationReminder(listOf(med),emptyList(),start.minusWeeks(1)))
        assertTrue(pendingMedicationReminder(listOf(med),emptyList(),end))
        assertFalse(pendingMedicationReminder(listOf(med),emptyList(),end,end.toLocalDate().plusDays(1)))
        assertEquals(med,Medication.fromJson(med.toJson()))
    }
    @Test fun openAndInvalidBoundariesDoNotWidenSchedulesAccidentally() {
        val after = Medication(time="08:00", reminders=true,scheduleStart="2026-11-02",scheduleDays=setOf(2))
        assertEquals(LocalDateTime.parse("2026-11-03T08:00"),nextMedicationReminder(listOf(after),emptyList(),now))
        val startGone = after.copy(scheduleStart="", scheduleEnd="2026-10-06")
        assertNull(nextMedicationReminder(listOf(startGone),emptyList(),now))
        assertEquals(1,medicationTimesOn(startGone,LocalDate.parse("2026-10-06")).size)
        assertNull(nextMedicationReminder(listOf(after.copy(scheduleEnd="2026-10-01")),emptyList(),now))
        assertNull(nextMedicationReminder(listOf(after.copy(scheduleStart="2026-02-31")),emptyList(),now))
        assertNull(nextMedicationReminder(listOf(after.copy(scheduleEnd="2026-11-02")),emptyList(),now))
    }
    @Test fun intervalUsesTheChosenFirstDateAndStopsAtTheEndDate() {
        val med = Medication(id="interval",time="08:00,20:00",reminders=true,
            scheduleStart="2026-10-03",scheduleEnd="2026-10-11",repeatIntervalDays="4",scheduleDays=setOf(1))
        val last=LocalDateTime.parse("2026-10-11T08:00")
        val today=now.withHour(20)
        assertEquals(today,nextMedicationReminder(listOf(med),emptyList(),now))
        val handled=MedicationLog(medicationId=med.id,scheduledFor=today.toString(),status="Skipped")
        assertEquals(last,nextMedicationReminder(listOf(med),listOf(handled),now))
        assertEquals(2,medicationTimesOn(med,last.toLocalDate()).size)
        assertTrue(medicationTimesOn(med,last.toLocalDate().plusDays(1)).isEmpty())
        assertTrue(medicationTimesOn(med,LocalDate.parse("2026-10-04")).isEmpty())
        assertFalse(pendingMedicationReminder(listOf(med),emptyList(),last,last.toLocalDate().plusDays(1)))
        assertNull(nextMedicationReminder(listOf(med),emptyList(),last.withHour(20)))
        assertEquals(med,Medication.fromJson(med.toJson()))
    }

    @Test fun malformedIntervalNeverFallsBackToWeekdays() {
        val base=Medication(time="08:00",reminders=true,scheduleStart="2026-11-02",repeatIntervalDays="21")
        assertEquals(LocalDateTime.parse("2026-11-02T08:00"),nextMedicationReminder(listOf(base),emptyList(),now))
        for (broken in listOf(base.copy(scheduleStart=""),base.copy(repeatIntervalDays=""),base.copy(repeatIntervalDays="0"),
            base.copy(repeatIntervalDays="366"),base.copy(repeatIntervalDays="bad"))) {
            assertFalse(medicationScheduleIsValid(broken))
            assertNull(nextMedicationReminder(listOf(broken),emptyList(),now))
        }
    }
    @Test fun archivedPrnAndDisabledNeverSchedule() {
        val base=Medication(reminders=true)
        assertNull(nextMedicationReminder(listOf(base.copy(active=false),base.copy(asNeeded=true),base.copy(reminders=false)),emptyList(),now))
    }
    @Test fun newFieldsRoundTripWithoutDiscardingNotes() {
        val med=Medication(asNeeded=true,remaining=12,refillAt=3,reason="keep")
        assertEquals(med,Medication.fromJson(med.toJson()))
        val log=MedicationLog(notes="Personal note",scheduledFor="2026-10-07T08:00")
        assertEquals(log,MedicationLog.fromJson(log.toJson()))
    }
}
