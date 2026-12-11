package com.lilyly.app

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Pure date calculations; never advances an unconfirmed period into a new cycle. */
data class CyclePreferences(
    val length: Int = 28,
    val periodLength: Int = 5,
    val lutealLength: Int = 14,
    val pmsDays: Int = 5,
    val mode: String = "Cycle",
    val contraception: String = "None",
    val useHistory: Boolean = true,
    val pregnancyDueDate: String = ""
)

internal fun storedDueDate(value: String): LocalDate? = runCatching { LocalDate.parse(value) }
    .getOrNull()?.takeIf { it.year in 1900..2100 }

internal fun CyclePreferences.visibleDueDate(): LocalDate? =
    if (mode == "Pregnancy") storedDueDate(pregnancyDueDate) else null

data class CyclePattern(val starts: List<LocalDate>, val length: Int, val irregular: Boolean, val samples: Int)

fun cyclePattern(dates: List<LocalDate>, preferences: CyclePreferences): CyclePattern =
    cyclePatternWithMarks(dates.associateWith { PeriodStartMark.AUTOMATIC }, preferences)

internal fun cyclePatternFromLogs(
    logs: List<CycleLog>, preferences: CyclePreferences, today: LocalDate = LocalDate.now()
): CyclePattern {
    val byDate = logs.asSequence().filter { it.period }.mapNotNull { log ->
        val date = runCatching { LocalDate.parse(log.date) }.getOrNull() ?: return@mapNotNull null
        if (date > today) null else date to log.periodStartMark
    }.toMap()
    return cyclePatternWithMarks(byDate, preferences)
}

private fun cyclePatternWithMarks(marks: Map<LocalDate, PeriodStartMark>, preferences: CyclePreferences): CyclePattern {
    val sorted = marks.keys.sorted()
    // Missing daily logs don't turn each bleeding day into a new period. A deliberate
    // start or continuation overrides that grouping without changing the bleeding log.
    val starts = sorted.filterIndexed { i, day ->
        when (marks.getValue(day)) {
            PeriodStartMark.START -> true
            PeriodStartMark.CONTINUATION -> false
            PeriodStartMark.AUTOMATIC -> i == 0 || ChronoUnit.DAYS.between(sorted[i - 1], day) > 10
        }
    }
    val intervals = starts.zipWithNext().map { (a, b) -> ChronoUnit.DAYS.between(a, b).toInt() }.takeLast(6)
    val plausible = intervals.filter { it in 15..90 }
    val length = if (preferences.useHistory && plausible.isNotEmpty()) plausible.average().roundToInt() else preferences.length
    val irregular = intervals.any { it !in 15..90 } || (plausible.size > 1 && plausible.max() - plausible.min() > 7)
    return CyclePattern(starts, length, irregular, plausible.size)
}

data class CycleDayState(val day: Int?, val phase: String, val predictedPeriod: Boolean = false, val fertile: Boolean = false, val ovulation: Boolean = false)

internal const val minimumIntervalsForPhaseDisplay = 3
internal const val noPhaseEstimate = "Phase not estimated"

internal enum class PhaseDisplayConfidence {
    PAUSED, NO_LOGS, CONTRACEPTION_CONTEXT, VARIABLE_INTERVALS, SPARSE_HISTORY, ESTIMATE
}

internal fun phaseDisplayConfidence(pattern: CyclePattern, preferences: CyclePreferences): PhaseDisplayConfidence = when {
    preferences.mode == "Pregnancy" -> PhaseDisplayConfidence.PAUSED
    pattern.starts.isEmpty() -> PhaseDisplayConfidence.NO_LOGS
    preferences.contraception in setOf("Hormonal","Other") -> PhaseDisplayConfidence.CONTRACEPTION_CONTEXT
    pattern.irregular -> PhaseDisplayConfidence.VARIABLE_INTERVALS
    pattern.samples < minimumIntervalsForPhaseDisplay -> PhaseDisplayConfidence.SPARSE_HISTORY
    else -> PhaseDisplayConfidence.ESTIMATE
}

/** Apply the display guard uniformly; never pretend that a calendar phase is an observation. */
internal fun displayedCycleDayState(date: LocalDate, pattern: CyclePattern, preferences: CyclePreferences): CycleDayState {
    val state = cycleDayState(date,pattern,preferences)
    if (state.day == null) return state
    val estimatedPhase = state.phase.endsWith(" phase")
    if (phaseDisplayConfidence(pattern,preferences) != PhaseDisplayConfidence.ESTIMATE) {
        return state.copy(phase=if(estimatedPhase) noPhaseEstimate else state.phase,fertile=false,ovulation=false)
    }
    return if (estimatedPhase) state.copy(phase="Estimated "+state.phase.lowercase(java.util.Locale.ROOT)) else state
}

fun cycleDayState(date: LocalDate, pattern: CyclePattern, preferences: CyclePreferences): CycleDayState {
    if (preferences.mode == "Pregnancy") return CycleDayState(null, "Pregnancy mode")
    val start = pattern.starts.lastOrNull { !it.isAfter(date) } ?: return CycleDayState(null, "Awaiting a period log")
    val elapsed = ChronoUnit.DAYS.between(start, date).toInt()
    val day = elapsed + 1
    val predicted = elapsed in pattern.length until pattern.length + preferences.periodLength
    if (elapsed >= pattern.length) return CycleDayState(day, if (predicted) "Estimated period" else "Cycle continuing", predicted)
    val ovulationDay = (pattern.length - preferences.lutealLength).coerceAtLeast(preferences.periodLength + 1)
    val showFertility = !pattern.irregular && preferences.contraception != "Hormonal"
    val phase = when {
        day <= preferences.periodLength -> "Menstrual phase"
        day < ovulationDay - 1 -> "Follicular phase"
        day <= ovulationDay + 1 -> "Ovulatory phase"
        else -> "Luteal phase"
    }
    return CycleDayState(day, phase, fertile = showFertility && day in (ovulationDay - 5)..(ovulationDay + 1), ovulation = showFertility && day == ovulationDay)
}
