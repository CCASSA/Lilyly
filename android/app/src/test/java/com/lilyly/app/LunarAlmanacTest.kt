package com.lilyly.app

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class LunarAlmanacTest {
    @Test fun publishedFullMoonFallsOnTheFollowingDayInNamibia() {
        val feb = LocalDate.of(2026, 2, 1)
        assertEquals(LunarTurn(feb, "Full moon", LocalTime.of(22, 9)),
            lunarTurns(feb, feb.plusDays(1), ZoneOffset.UTC).single())
        val namibia = ZoneId.of("Africa/Windhoek")
        assertTrue(lunarTurns(feb, feb.plusDays(1), namibia).isEmpty())
        assertEquals(LunarTurn(feb.plusDays(1), "Full moon", LocalTime.of(0, 9)),
            lunarTurns(feb.plusDays(1), feb.plusDays(2), namibia).single())
        assertEquals(.5, lunarFraction(Instant.parse("2026-02-01T22:09:00Z")), 0.0)
    }
    @Test fun publishedTimesUseDstAndDoNotDependOnHemispherePreference() {
        val date = LocalDate.of(2026, 3, 1)
        val events = lunarTurns(date, date.plusMonths(1), ZoneId.of("America/New_York"))
        assertEquals(LunarTurn(date.withDayOfMonth(3), "Full moon", LocalTime.of(6, 38)), events.first())
        assertEquals(LunarTurn(date.withDayOfMonth(18), "New moon", LocalTime.of(21, 23)), events[2])
    }
    @Test fun offlinePublishedTableIsCompleteAndFallbackHasNoInventedExactTime() {
        assertEquals(643, OfflineMoonPhases.all.size)
        assertTrue(OfflineMoonPhases.all.zipWithNext().all { (a,b) ->
            b.index == (a.index+1)%4 && Duration.between(a.instant,b.instant).toHours() in 140L..211L
        })
        val date = LocalDate.of(2037, 1, 1)
        assertTrue(lunarTurns(date, date.plusMonths(1), ZoneOffset.UTC).let {
            it.isNotEmpty() && it.all { event -> event.localTime == null }
        })
    }
    @Test fun referenceNewMoonFallsOnDifferentLocalDates() {
        val from=LocalDate.of(2000,1,6)
        val utc=lunarTurns(from,from.plusDays(2),ZoneOffset.UTC).single()
        val east=lunarTurns(from,from.plusDays(2),ZoneId.of("Pacific/Auckland")).single()
        assertEquals(LunarTurn(from,"New moon"),utc)
        assertEquals(utc.copy(date=from.plusDays(1)),east)
    }
    @Test fun joiningMonthsDoesNotDropOrDoubleCountTurnsAcrossDst() {
        val a=LocalDate.of(2025,3,1);val b=a.plusMonths(1);val c=b.plusMonths(1)
        val zone=ZoneId.of("Europe/London")
        val all=lunarTurns(a,c,zone)
        assertEquals(8,all.size)
        assertEquals(all,lunarTurns(a,b,zone)+lunarTurns(b,c,zone))
        assertTrue(all.zipWithNext().all { (first,next) -> next.date.toEpochDay()-first.date.toEpochDay() in 6L..9L })
    }
    @Test fun moonPageKeepsReflectionDateAndCreationTimeSeparateAcrossRestore() {
        val date=LocalDate.of(2000,1,6)
        val draft=moonReflectionDraft(date,ZoneOffset.UTC)
        val page=JournalEntry.fromJson(draft.toJson())
        assertEquals(date.toString(),page.reflectionDate)
        assertNotEquals(date.toString(),page.createdAt.take(10))
        assertTrue(pagePieces(page.canvasJson).single().content.contains(date.toString()))
        val thread=dayThreads(emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),listOf(page),emptyList(),emptyList()).single()
        assertEquals(page.id,thread.pageId)
        assertEquals(date.toString(),thread.date)
        val old=page.toJson().apply {remove("reflectionDate")}
        assertTrue(JournalEntry.fromJson(old).reflectionDate.isBlank())
    }
    @Test fun historicalCyclesRemainOrderedAndPositive() {
        val from=LocalDate.of(1995,12,1)
        val phases=lunarTurns(from,from.plusDays(31),ZoneOffset.UTC).map {it.phase}
        assertEquals(4,phases.distinct().size)
        assertTrue(lunarFraction(Instant.parse("1995-12-01T12:00:00Z")) in 0.0..1.0)
    }
}
