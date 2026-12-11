package com.lilyly.app

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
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

internal fun medicationScheduleDate(value: String): LocalDate? =
    runCatching { LocalDate.parse(value) }.getOrNull()?.takeIf { it.year in 1..9999 }

internal data class MedicationDateRange(val start: LocalDate?, val end: LocalDate?) {
    operator fun contains(date: LocalDate): Boolean =
        (start == null || date >= start) && (end == null || date <= end)

    companion object {
        fun from(med: Medication): MedicationDateRange? {
            val start = medicationScheduleDate(med.scheduleStart)
            val end = medicationScheduleDate(med.scheduleEnd)
            if ((med.scheduleStart.isNotEmpty() && start == null) ||
                (med.scheduleEnd.isNotEmpty() && end == null) ||
                (start != null && end != null && start > end)) return null
            return MedicationDateRange(start, end)
        }
    }
}

internal fun medicationInterval(value: String?): Long? =
    value?.takeIf { it.all(Char::isDigit) }?.toLongOrNull()?.takeIf { it in 2L..365L }

internal fun medicationScheduleIsValid(med: Medication): Boolean {
    val range = MedicationDateRange.from(med) ?: return false
    return if (med.repeatIntervalDays == null)
        medicationTimes(med.time).isNotEmpty() && med.scheduleDays.any { it in allMedicationDays }
    else validMedicationTimes(med.time) && range.start != null && medicationInterval(med.repeatIntervalDays) != null
}

internal fun medicationTimesOn(med: Medication, date: LocalDate): List<LocalTime> {
    val range = MedicationDateRange.from(med) ?: return emptyList()
    if (date !in range || !medicationScheduleIsValid(med)) return emptyList()
    val scheduled = if (med.repeatIntervalDays == null) date.dayOfWeek.value in med.scheduleDays
        else ChronoUnit.DAYS.between(checkNotNull(range.start), date) % checkNotNull(medicationInterval(med.repeatIntervalDays)) == 0L
    return if (scheduled) medicationTimes(med.time) else emptyList()
}

internal fun medicationRecurrenceLabel(med: Medication): String =
    if (med.repeatIntervalDays == null) medicationDaysLabel(med.scheduleDays)
    else medicationInterval(med.repeatIntervalDays)?.let { "Every $it days" } ?: "Interval not set"

internal fun medicationDaysLabel(days: Set<Int>): String = when {
    days == allMedicationDays -> "Every day"
    days.isEmpty() -> "No days selected"
    else -> DayOfWeek.values().filter { it.value in days }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) }
}

fun nextMedicationReminder(medications: List<Medication>, logs: List<MedicationLog>, now: LocalDateTime): LocalDateTime? {
    val recorded = logs.groupBy { it.medicationId }.mapValues { (_, rows) -> rows.map { it.scheduledFor }.toSet() }
    return medications.asSequence().filter { it.active && it.reminders && !it.asNeeded }.flatMap { med ->
        val range = MedicationDateRange.from(med) ?: return@flatMap emptySequence()
        if (!medicationScheduleIsValid(med)) return@flatMap emptySequence()
        val handled = recorded[med.id].orEmpty()
        val anchor = maxOf(now.toLocalDate(), range.start ?: now.toLocalDate())
        val times = medicationTimes(med.time)
        val interval = medicationInterval(med.repeatIntervalDays)
        val starts = if (interval != null) {
            val offset = ChronoUnit.DAYS.between(checkNotNull(range.start), anchor)
            sequenceOf(anchor.plusDays((interval - offset % interval) % interval) to interval)
        } else med.scheduleDays.asSequence().filter { it in allMedicationDays }.map { weekday ->
            anchor.plusDays(((weekday - anchor.dayOfWeek.value + 7) % 7).toLong()) to 7L
        }
        starts.flatMap { (firstDay, intervalDays) ->
            times.asSequence().mapNotNull { time ->
                generateSequence(firstDay.atTime(time)) { it.plusDays(intervalDays) }
                    .takeWhile { it.toLocalDate() in range }
                    .firstOrNull { it.isAfter(now) && it.toString() !in handled }
            }
        }
    }.minOrNull()
}

fun pendingMedicationReminder(
    medications: List<Medication>, logs: List<MedicationLog>, at: LocalDateTime,
    deliveredOn: LocalDate = at.toLocalDate()
): Boolean = medications.any { med ->
    med.active && med.reminders && !med.asNeeded &&
        MedicationDateRange.from(med)?.contains(deliveredOn) == true &&
        at.toLocalTime() in medicationTimesOn(med, at.toLocalDate()) &&
        logs.none { it.medicationId == med.id && it.scheduledFor == at.toString() }
}
