package com.lilyly.app

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CycleObservationHistoryTest {
    private val today=LocalDate.parse("2026-11-15")
    @Test fun historyIncludesOnlyRealDatesAndTheirDifferentRatings() {
        val rows=listOf(
            CycleLog(date=today.toString(), selections=setOf("Fatigue","My wording"), observationIntensity=mapOf("Fatigue" to ObservationIntensity.MILD)),
            CycleLog(date=today.minusDays(29).toString(),selections=setOf("Fatigue")),
            CycleLog(date=today.minusDays(30).toString(),selections=setOf("Fatigue"), observationIntensity=mapOf("Fatigue" to ObservationIntensity.STRONG)),
            CycleLog(date=today.minusDays(1).toString(),notes="Not a recorded symptom"),
            CycleLog(date=today.plusDays(1).toString(),selections=setOf("Future label")),
            CycleLog(date="invalid",selections=setOf("Invalid label"))
        )
        val month=cycleObservationHistory(rows,today,30)
        assertEquals(setOf("Fatigue","My wording"),month.keys)
        assertEquals(listOf(RecordedObservation(today,ObservationIntensity.MILD),
            RecordedObservation(today.minusDays(29),null)),month["Fatigue"])
        assertEquals(ObservationIntensity.STRONG,cycleObservationHistory(rows,today,null)["Fatigue"]!!.last().intensity)
    }

    @Test fun copyHasOnlyDatedObservationsSelectedForTheWindow() {
        val visits = listOf(
            RecordedObservation(today.minusDays(1), null),
            RecordedObservation(today, ObservationIntensity.STRONG),
            RecordedObservation(today, ObservationIntensity.MILD),
            RecordedObservation(today.minusDays(30), ObservationIntensity.MODERATE),
            RecordedObservation(today.plusDays(1), ObservationIntensity.MODERATE)
        )
        val copy = cycleObservationCopy("My label\nsecond line", visits, today, 30, true)
        assertTrue(copy.contains("Symptom: My label second line"))
        assertEquals(listOf("$today · Strong", "${today.minusDays(1)} · Not rated"),
            copy.lines().filter { it.firstOrNull()?.isDigit() == true })
        assertFalse(cycleObservationCopy("My label", visits, today, 30, false).contains("Strong"))
    }
}
