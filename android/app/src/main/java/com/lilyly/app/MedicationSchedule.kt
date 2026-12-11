package com.lilyly.app

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import java.time.LocalTime

/** Daily wall-clock times. Legacy single-time values remain supported. */
fun medicationTimes(value:String):List<LocalTime> = value.split(',').mapNotNull {
    runCatching {LocalTime.parse(it.trim())}.getOrNull()
}.distinct().sorted()
fun validMedicationTimes(value:String):Boolean = value.isNotBlank() && value.split(',').all {
    Regex("[0-2][0-9]:[0-5][0-9]").matches(it.trim()) && runCatching {LocalTime.parse(it.trim())}.isSuccess
}
internal val allMedicationDays = (1..7).toSet()

internal fun medicationTimesOn(med: Medication, date: LocalDate): List<LocalTime> =
    if (date.dayOfWeek.value in med.scheduleDays) medicationTimes(med.time) else emptyList()

internal fun medicationDaysLabel(days: Set<Int>): String = when {
    days == allMedicationDays -> "Every day"
    days.isEmpty() -> "No days selected"
    else -> DayOfWeek.values().filter { it.value in days }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
}

fun nextMedicationReminder(medications: List<Medication>, logs: List<MedicationLog>, now: LocalDateTime): LocalDateTime? {
    val recorded = logs.groupBy { it.medicationId }.mapValues { (_, rows) -> rows.map { it.scheduledFor }.toSet() }
    return medications.asSequence().filter { it.active && it.reminders && !it.asNeeded }.flatMap { med ->
        val handled = recorded[med.id].orEmpty()
        (0L..7L).asSequence().flatMap { offset ->
            val day = now.toLocalDate().plusDays(offset)
            medicationTimesOn(med, day).asSequence().map { day.atTime(it) }
        }.filter { it.isAfter(now) }.map { first ->
            generateSequence(first) { it.plusWeeks(1) }.first { it.toString() !in handled }
        }
    }.minOrNull()
}

fun pendingMedicationReminder(medications: List<Medication>, logs: List<MedicationLog>, at: LocalDateTime): Boolean =
    medications.any { med ->
        med.active && med.reminders && !med.asNeeded && at.toLocalTime() in medicationTimesOn(med, at.toLocalDate()) &&
            logs.none { it.medicationId == med.id && it.scheduledFor == at.toString() }
    }
