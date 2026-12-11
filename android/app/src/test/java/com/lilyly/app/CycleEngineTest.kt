package com.lilyly.app

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import org.json.JSONObject

class CycleEngineTest {
    private val start = LocalDate.of(2026, 9, 1)
    private val prefs = CyclePreferences()
    @Test fun spacingAndContextCanHidePhasesWithoutLosingDayOrPeriodEstimate() {
        val patterns=(1..4).map {count -> cyclePattern(List(count) {start.plusDays(28L*it)},prefs)}
        patterns.take(3).forEach {p->
            val last=p.starts.last()
            val display=displayedCycleDayState(last.plusDays(13),p,prefs)
            assertEquals(14,display.day)
            assertEquals(noPhaseEstimate,display.phase)
            assertFalse(display.fertile)
            assertFalse(display.ovulation)
            assertTrue(displayedCycleDayState(last.plusDays(28),p,prefs).predictedPeriod)
        }
        val regular=patterns.last()
        val peak=regular.starts.last().plusDays(13)
        assertEquals("Estimated ovulatory phase",displayedCycleDayState(peak,regular,prefs).phase)
        assertTrue(displayedCycleDayState(peak,regular,prefs).ovulation)
        listOf("Hormonal","Other").forEach { choice ->
            val hidden=displayedCycleDayState(peak,regular,prefs.copy(contraception=choice))
            assertEquals(noPhaseEstimate,hidden.phase)
            assertFalse(hidden.ovulation)
        }
        val variable=cyclePattern(listOf(start,start.plusDays(24),start.plusDays(58),start.plusDays(84)),prefs)
        assertEquals(PhaseDisplayConfidence.VARIABLE_INTERVALS,phaseDisplayConfidence(variable,prefs))
        assertFalse(displayedCycleDayState(start.plusDays(97),variable,prefs).fertile)
        assertNull(displayedCycleDayState(peak,regular,prefs.copy(mode="Pregnancy")).day)
    }
    @Test fun dueDateIsExplicitAndVisibleOnlyInPregnancyMode() {
        val date = start.plusDays(100)
        val pregnancy = prefs.copy(mode = "Pregnancy", pregnancyDueDate = date.toString())
        assertEquals(date, pregnancy.visibleDueDate())
        assertNull(pregnancy.copy(mode = "Cycle").visibleDueDate())
        assertNull(pregnancy.copy(pregnancyDueDate = "2026-02-30").visibleDueDate())
        assertNull(pregnancy.copy(pregnancyDueDate = "").visibleDueDate())
        assertNull(cycleDayState(start, cyclePattern(listOf(start), pregnancy), pregnancy).day)
    }
    @Test fun missingBleedingDaysDoNotBecomeExtraPeriods() {
        val pattern = cyclePattern(listOf(start, start.plusDays(2), start.plusDays(4), start.plusDays(29)), prefs)
        assertEquals(listOf(start, start.plusDays(29)), pattern.starts)
        assertEquals(29, pattern.length)
    }
    @Test fun explicitStartsOverrideGroupingWithoutDiscardingBleeding() {
        fun log(offset: Long, mark: PeriodStartMark, bleeding: Boolean = true) =
            CycleLog(date = start.plusDays(offset).toString(), period = bleeding, periodStartMark = mark)
        val entries = listOf(
            log(0, PeriodStartMark.CONTINUATION), log(1, PeriodStartMark.START),
            log(2, PeriodStartMark.AUTOMATIC), log(8, PeriodStartMark.START),
            log(27, PeriodStartMark.START, bleeding = false), log(36, PeriodStartMark.AUTOMATIC),
            log(60, PeriodStartMark.START)
        )
        val today = start.plusDays(39)
        val pattern = cyclePatternFromLogs(entries, prefs, today)
        assertEquals(listOf(1L, 8L, 36L).map(start::plusDays), pattern.starts)
        assertEquals(2, cycleDayState(start.plusDays(9), pattern, prefs).day)
        assertTrue(pattern.irregular)
        assertEquals(2, cycleChapters(entries, today).last().bleedingDays)
        assertEquals(PeriodStartMark.START, CycleLog.fromJson(entries[1].toJson()).periodStartMark)
        assertEquals(PeriodStartMark.AUTOMATIC, CycleLog.fromJson(JSONObject()).periodStartMark)
    }
    @Test fun overdueCycleIsNeverSilentlyRolledForward() {
        val pattern = cyclePattern(listOf(start), prefs)
        val day = cycleDayState(start.plusDays(45), pattern, prefs)
        assertEquals(46, day.day)
        assertFalse(day.fertile)
        assertFalse(day.predictedPeriod)
        assertEquals("Cycle continuing", day.phase)
    }
    @Test fun noHistoryAndPregnancyDoNotInventCycles() {
        assertNull(cycleDayState(start, cyclePattern(emptyList(), prefs), prefs).day)
        assertNull(cycleDayState(start, cyclePattern(listOf(start), prefs), prefs.copy(mode = "Pregnancy")).day)
    }
    @Test fun irregularAndHormonalContextsSuppressFertility() {
        val irregular = cyclePattern(listOf(start, start.plusDays(20), start.plusDays(60)), prefs)
        assertTrue(irregular.irregular)
        assertFalse(cycleDayState(start.plusDays(74), irregular, prefs).fertile)
        assertFalse(cycleDayState(start.plusDays(13), cyclePattern(listOf(start), prefs), prefs.copy(contraception = "Hormonal")).fertile)
    }
    @Test fun historicalDatesUseTheirOwnPeriodStart() {
        val pattern = cyclePattern(listOf(start, start.plusDays(28)), prefs)
        assertEquals(5, cycleDayState(start.plusDays(4), pattern, prefs).day)
        assertNull(cycleDayState(start.minusDays(1), pattern, prefs).day)
    }
    @Test fun manualLengthCanOverrideHistory() {
        val manual = prefs.copy(length = 32, useHistory = false)
        assertEquals(32, cyclePattern(listOf(start, start.plusDays(28)), manual).length)
    }
    @Test fun existingCycleJsonKeepsNotesAndDefaultsNewFieldsSafely() {
        val old = CycleLog.fromJson(JSONObject("""{"id":"old","date":"2026-09-01","notes":"keep me","symptoms":"custom symptom","flow":"Heavy","period":true}"""))
        assertEquals("keep me", old.notes)
        assertFalse(old.ratingsRecorded)
        assertTrue(old.selections.isEmpty())
        val updated = old.copy(selections = setOf("Anxious", "My own tag"))
        val restored = CycleLog.fromJson(updated.toJson())
        assertEquals(updated, restored)
    }
    @Test fun journalMigrationKeepsLegacyWritingAndNewCanvas() {
        val old = JournalEntry.fromJson(JSONObject("""{"id":"page","body":"old writing","imageUri":"content://owned/photo","inkJson":"[]"}"""))
        assertEquals("old writing", old.body)
        assertEquals("[]", old.canvasJson)
        val piece = PagePiece(content = "A pressed thought", x = .2f, rotation = 12f)
        val updated = old.copy(canvasJson = piecesJson(listOf(piece)), favorite = true, notebook = "My grimoire")
        val restored = JournalEntry.fromJson(updated.toJson())
        assertEquals(updated, restored)
        assertEquals(piece, pagePieces(restored.canvasJson).single())
    }
    @Test fun quickCheckInDoesNotInventNumericObservations() {
        val quick = MentalCheckIn(feelings = setOf("Calm", "Tired"), detailedRatings = false)
        val restored = MentalCheckIn.fromJson(quick.toJson())
        assertFalse(restored.detailedRatings)
        assertEquals(quick.feelings, restored.feelings)
        assertTrue(MentalCheckIn.fromJson(JSONObject("""{"mood":7}""")).detailedRatings)
    }

}
