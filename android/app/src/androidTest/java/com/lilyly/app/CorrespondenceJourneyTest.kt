package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CorrespondenceJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun writeAndFindAPersonalMeaningWithoutChangingGrimoirePages() {
        lateinit var existing: JournalEntry
        rule.runOnUiThread {
            val store = AppStore(rule.activity)
            existing = JournalEntry(section="Grimoire",title="Older Grimoire page",body="Keep these words")
            store.upsertJournal(existing)
            rule.activity.setContent { LilylyApp(store) }
        }
        rule.onNodeWithText("More").performClick()
        rule.onNodeWithText("Ritual room · spells & intentions").performClick()
        rule.onNodeWithTag("ritual-list").performScrollToNode(hasText("Open personal correspondences"))
        rule.onNodeWithText("Open personal correspondences").performClick()
        val book = rule.onNodeWithTag("journal-list")
        rule.onNodeWithText("Start with a topic").performClick()
        book.performScrollToNode(hasText("Plants & herbs"))
        rule.onNodeWithText("Plants & herbs").performClick()
        val editor = rule.onNodeWithTag("journal-editor")
        rule.onNodeWithText("Page title").performTextInput("My rain symbol")
        editor.performScrollToNode(hasText("Write, paste, remember…"))
        rule.onNodeWithText("Write, paste, remember…").performTextInput("A reminder of taking time to begin again.")
        rule.onNodeWithContentDescription("Save").performClick()
        lateinit var kept: JournalEntry
        rule.runOnIdle {
            val loaded = AppStore(rule.activity)
            kept = loaded.journalEntries.single { it.section == correspondenceBook && it.title == "My rain symbol" }
            assertEquals("Plants & herbs", kept.tags)
            assertEquals("A reminder of taking time to begin again.", kept.body)
            assertEquals("Keep these words", loaded.journalEntries.single { it.id == existing.id }.body)
        }
        book.performScrollToNode(hasText("Search pages & tags"))
        rule.onNodeWithText("Search pages & tags").performTextInput("PLANTS")
        book.performScrollToNode(hasTestTag("journal-page-${kept.id}"))
        rule.onNodeWithTag("journal-page-${kept.id}").assertIsDisplayed()
        rule.onNodeWithTag("journal-page-${existing.id}").assertDoesNotExist()
    }
}
