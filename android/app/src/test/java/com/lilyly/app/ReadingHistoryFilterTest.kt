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
}
