package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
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
    @Test fun largeTextCanLogSymptomsForPastNotebookDateWithoutChangingToday() {
        val today = LocalDate.now()
        val earlier = today.minusDays(3)
        var previous = emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure = SecurePreferences(rule.activity)
                previous = mapOf("cycle" to secure.get("cycle","[]"),"settings" to secure.get("settings","{}"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store = AppStore(rule.activity)
                store.updateCyclePreferences(CyclePreferences(mode="Pregnancy"))
                store.upsertCycle(CycleLog(date=earlier.toString(),pregnancyNote=PregnancyDayNote(questions="Keep this"),selections=setOf("Earlier words")))
                store.upsertCycle(CycleLog(date=today.toString(),notes="Leave today alone"))
                rule.activity.setContent {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density,fontScale=2f)) {
                        MaterialTheme { CycleScreen(store) }
                    }
                }
            }
            rule.onNodeWithTag("cycle-screen").performScrollToNode(hasText("Open pregnancy notebook"))
            rule.onNodeWithText("Open pregnancy notebook").performClick()
            val open = "Log symptoms for $earlier"
            rule.onNodeWithTag("pregnancy-notebook").performScrollToNode(hasText(open))
            rule.onNodeWithText(open).assertIsDisplayed().performClick()
            val search = rule.onNodeWithText("Search symptoms or groups")
            search.performTextInput("bleeding gums")
            search.performImeAction()
            rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Bleeding gums"))
            rule.onNodeWithText("Bleeding gums").assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Checkbox)).performClick()
            rule.onNodeWithText("Done · 2 selected").performClick()
            rule.onNodeWithText("Save this day").assertIsDisplayed().performClick()
            rule.runOnIdle {
                val logs=AppStore(rule.activity).cycleLogs.associateBy {it.date}
                val past=logs.getValue(earlier.toString())
                assertEquals(setOf("Earlier words","Bleeding gums"),past.selections)
                assertEquals("Keep this",past.pregnancyNote.questions)
                assertEquals("Leave today alone",logs.getValue(today.toString()).notes)
                assertTrue(logs.getValue(today.toString()).selections.isEmpty())
            }
        } finally {
            rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}
        }
    }
}
