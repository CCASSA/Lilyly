package com.lilyly.app

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ReadingHistoryFilterTest {
    @Test fun windowsUseTheRecordedLocalDateAndRespectBookSelection() {
        val today = LocalDate.of(2026, 12, 11)
        fun row(id: String, stamp: String) = ReadingSession(id=id, startedAt=stamp, endedAt=stamp, seconds=60, firstPosition=0, lastPosition=0)
        val recent = row("recent", "2026-12-05T01:00:00+14:00")
        val earlier = row("earlier", "2026-12-04T23:30:00-10:00")
        val invalid = row("invalid", "invalid")
        val a = LibraryBook(id="a", title="First", format="PDF", units=2, readingSeconds=999, sessions=listOf(recent, invalid))
        val b = LibraryBook(id="b", title="Second", format="PDF", units=2, readingSeconds=60, sessions=listOf(earlier))
        assertEquals(listOf(recent), readingHistoryRows(listOf(a,b),today,ReadingWindow.WEEK).map { it.session })
        assertEquals(listOf(earlier), readingHistoryRows(listOf(a,b),today,ReadingWindow.MONTH,"b").map { it.session })
        assertTrue(readingHistoryRows(listOf(a,b),today,ReadingWindow.WEEK,"b").isEmpty())
        assertEquals(2, readingHistoryRows(listOf(a,b),today).size)
        assertEquals(999L,a.readingSeconds)
    }

    @Test fun dailyTotalsUseRecordedDateCountBooksOnceAndExcludeUndatedTime() {
        val today = LocalDate.of(2026, 12, 11)
        fun session(id: String, start: String, end: String = start, seconds: Long = 60) =
            ReadingSession(id, start, end, seconds, 0, 0)
        val a = LibraryBook(id="a", title="Same title", format="PDF", units=2, readingSeconds=900, sessions=listOf(
            session("one", "2026-12-10T23:59:00+02:00", "2026-12-11T00:01:00+02:00", 120),
            session("two", "2026-12-10T01:00:00+14:00"),
            session("earlier", "2026-11-01T10:00:00+02:00")
        ))
        val b = LibraryBook(id="b", title="Same title", format="PDF", units=2, readingSeconds=120, sessions=listOf(
            session("three", "2026-12-10T10:00:00-10:00"),
            session("four", "2026-12-11T01:00:00+14:00")
        ))
        val recent = readingHistoryRows(listOf(a,b), today, ReadingWindow.WEEK)
        assertEquals(listOf(ReadingDay(today,60,1,1), ReadingDay(today.minusDays(1),240,3,2)), readingDays(recent))
        val onlyA = readingHistoryRows(listOf(a,b), today, ReadingWindow.WEEK, "a")
        assertEquals(listOf(ReadingDay(today.minusDays(1),180,2,1)), readingDays(onlyA))
        assertTrue(readingDays(emptyList()).isEmpty())
    }
}
