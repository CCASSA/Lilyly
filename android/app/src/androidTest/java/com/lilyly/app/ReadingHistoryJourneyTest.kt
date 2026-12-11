package com.lilyly.app
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
@RunWith(AndroidJUnit4::class)
class ReadingHistoryJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    private var previous=emptyMap<String,String>()
    @org.junit.After fun restoreFixture() {if(previous.isNotEmpty())rule.runOnUiThread {SecurePreferences(rule.activity).writeBatch(previous)}}
    @Test fun timeAndBookFiltersNarrowTheListWithoutDiscardingSessions() {
        rule.runOnUiThread {
            val secure = SecurePreferences(rule.activity)
            previous = mapOf("books" to secure.get("books", "[]"))
            secure.writeBatch(mapOf("books" to "[]"))
            val store = AppStore(rule.activity)
            fun seed(id: String, title: String, ago: Long, seconds: Long) {
                val stamp = LocalDate.now().minusDays(ago).atTime(10, 0).atOffset(ZoneOffset.UTC)
                val session = ReadingSession(startedAt = stamp.toString(), endedAt = stamp.plusSeconds(seconds).toString(),
                    seconds = seconds, firstPosition = 0, lastPosition = 1)
                store.saveBook(keepReadingSession(LibraryBook(id=id,title=title,format="PDF",units=4), session))
            }
            seed("old-filter-book", "An older book", 12, 600)
            seed("new-filter-book", "A recent book", 2, 720)
            rule.activity.setContent { LilylyTheme(true) { ReadingHistoryScreen(store, {}, { _, _ -> }) } }
        }
        val list = rule.onNodeWithTag("reading-history")
        list.performScrollToNode(hasText("7 days"))
        rule.onNodeWithText("7 days").performClick()
        list.performScrollToNode(hasText("1 recorded session in this view"))
        rule.onNodeWithText("1 recorded session in this view").assertIsDisplayed()
        list.performScrollToNode(hasText("All books"))
        rule.onNodeWithText("All books").performClick()
        rule.onNodeWithText("An older book").performClick()
        list.performScrollToNode(hasText("No sessions match these filters."))
        rule.onNodeWithText("No sessions match these filters.").assertIsDisplayed()
        list.performScrollToNode(hasText("Clear filters"))
        rule.onNodeWithText("Clear filters").performClick()
        list.performScrollToNode(hasText("Time among your saved books"))
        rule.onNodeWithText("Time among your saved books").assertIsDisplayed()
        rule.runOnIdle { assertEquals(2, AppStore(rule.activity).books.sumOf { it.sessions.size }) }
    }
    @Test fun byDayUsesFiltersWithoutCountingLegacyTimeOrHidingSessionControlsPermanently() {
        rule.runOnUiThread {
            val secure = SecurePreferences(rule.activity)
            previous = mapOf("books" to secure.get("books", "[]"))
            secure.writeBatch(mapOf("books" to "[]"))
            val store = AppStore(rule.activity)
            val start = LocalDate.now().minusDays(1).atTime(23, 58).atOffset(ZoneOffset.ofHours(2))
            fun book(id: String, title: String, seconds: Long) =
                keepReadingSession(LibraryBook(id=id,title=title,format="PDF",units=3,readingSeconds=600),
                    ReadingSession(startedAt=start.toString(),endedAt=start.plusSeconds(seconds).toString(),
                        seconds=seconds,firstPosition=0,lastPosition=1))
            store.saveBook(book("day-a", "Book A", 180))
            store.saveBook(book("day-b", "Book B", 240))
            rule.activity.setContent { LilylyTheme(true) { ReadingHistoryScreen(store, {}, { _, _ -> }) } }
        }
        val list = rule.onNodeWithTag("reading-history")
        list.performScrollToNode(hasText("By day"))
        rule.onNodeWithText("By day").performClick()
        list.performScrollToNode(hasText("2 sessions · 2 books"))
        rule.onNodeWithText("2 sessions · 2 books").assertIsDisplayed()
        list.performScrollToNode(hasText("7 min"))
        rule.onNodeWithText("7 min").assertIsDisplayed()
        list.performScrollToNode(hasText("All books"))
        rule.onNodeWithText("All books").performClick()
        rule.onNodeWithText("Book B").performClick()
        list.performScrollToNode(hasText("1 session · 1 book"))
        rule.onNodeWithText("1 session · 1 book").assertIsDisplayed()
        list.performScrollToNode(hasText("Sessions"))
        rule.onNodeWithText("Sessions").performClick()
        list.performScrollToNode(hasText("Remove session"))
        rule.onNodeWithText("Remove session").assertIsDisplayed()
        rule.runOnIdle { assertEquals(2, AppStore(rule.activity).books.sumOf { it.sessions.size }) }
    }
    @Test fun datedSessionsKeepLegacyTimeAndOpenTheirRecordedPlace() {
        var opened=""
        rule.runOnUiThread {
            val secure=SecurePreferences(rule.activity)
            previous=mapOf("books" to secure.get("books","[]"))
            secure.writeBatch(mapOf("books" to "[]"))
            val store=AppStore(rule.activity)
            val session=ReadingSession(startedAt="2026-10-22T20:00:00+02:00",endedAt="2026-10-22T20:12:00+02:00",seconds=720,firstPosition=0,lastPosition=3)
            store.saveBook(keepReadingSession(LibraryBook(id="history-fixture",title="The Moonlit Garden",author="Lilyly fixture",format="EPUB",units=8,readingSeconds=300,position=3,bookmarks=setOf(2)),session))
            val reloaded=AppStore(rule.activity)
            assertEquals(1020L,reloaded.books.single().readingSeconds)
            assertEquals(1,reloaded.books.single().sessions.size)
            rule.activity.setContent {LilylyTheme(true){ReadingHistoryScreen(store,{}, {id,position->opened="$id:$position"})}}
        }
        rule.onNodeWithText("5 min from earlier versions has no dated session history.").assertExists()
        rule.onNodeWithTag("reading-history").performScrollToNode(hasText("Return to this place"))
        rule.onNodeWithText("Return to this place").performScrollTo().performClick()
        rule.runOnUiThread {assertEquals("history-fixture:3",opened)}
        rule.onNodeWithTag("reading-history").performScrollToNode(hasText("Remove session"))
        rule.onNodeWithText("Remove session").performClick()
        rule.onNodeWithText("Keep session").performClick()
        rule.runOnUiThread {assertEquals(1,AppStore(rule.activity).books.single().sessions.size)}
        val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(rule.activity.filesDir,"reading-history.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()
        rule.onNodeWithText("Remove session").performClick()
        rule.onNodeWithText("Remove recorded time").performClick()
        rule.onNodeWithText("Your next chapter starts here").assertExists()
        rule.runOnUiThread {
            val restored=AppStore(rule.activity).books.single()
            assertTrue(restored.sessions.isEmpty())
            assertEquals(300L,restored.readingSeconds)
            assertEquals(3,restored.position)
            assertEquals(setOf(2),restored.bookmarks)
        }
    }
}
