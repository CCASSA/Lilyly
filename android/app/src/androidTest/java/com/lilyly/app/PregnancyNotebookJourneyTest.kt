package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PregnancyNotebookJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun datedNotesSurviveModeChangesWithoutOverwritingDailyLog() {
        val today=LocalDate.now().toString()
        lateinit var store: AppStore
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("cycle" to secure.get("cycle","[]"),"settings" to secure.get("settings","{}"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                store=AppStore(rule.activity)
                store.upsertCycle(CycleLog(date=today,notes="Independent daily note",wakingTemperature="36.60"))
                store.updateCyclePreferences(CyclePreferences(mode="Pregnancy"))
                rule.activity.setContent {MaterialTheme {CycleScreen(store)}}
            }
            rule.onNodeWithText("Open pregnancy notebook").performClick()
            rule.onNodeWithText("Write for today").performClick()
            rule.onNodeWithText("Questions I want to ask").performScrollTo().performTextReplacement("A synthetic appointment question")
            rule.onNodeWithText("Save note").performClick()
            rule.onNodeWithTag("pregnancy-notebook").performScrollToNode(hasText("Edit note for $today"))
            rule.onNodeWithText("Questions · A synthetic appointment question").assertExists()
            rule.onNodeWithText("Close notebook").performClick()
            rule.runOnUiThread {
                val reread=AppStore(rule.activity).cycleLogs.single()
                assertEquals("A synthetic appointment question",reread.pregnancyNote.questions)
                assertEquals("Independent daily note",reread.notes)
                assertEquals("36.60",reread.wakingTemperature)
                store.updateCyclePreferences(CyclePreferences(mode="Cycle"))
            }
            rule.onNodeWithText("Open pregnancy notebook").performClick()
            rule.onNodeWithTag("pregnancy-notebook").performScrollToNode(hasText("Edit note for $today"))
            rule.onNodeWithText("Edit note for $today").performClick()
            rule.onNodeWithText("Remove pregnancy note").performScrollTo().performClick()
            rule.onNodeWithText("Remove note").performClick()
            rule.runOnUiThread {
                val reread=AppStore(rule.activity).cycleLogs.single()
                assertFalse(reread.pregnancyNote.hasText())
                assertEquals("Independent daily note",reread.notes)
                assertEquals("Cycle",AppStore(rule.activity).cyclePreferences.mode)
            }
        } finally {
            rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}
        }
    }
}
