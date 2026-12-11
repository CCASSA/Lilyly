package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyCycleRemovalJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()

    @Test fun removeRequiresConfirmationAndKeepsPregnancyAndOtherDateRecords() {
        val day=LocalDate.now().minusDays(3)
        val earlier=CycleLog(date=day.minusDays(1).toString(),selections=setOf("Bloating"),notes="Another day")
        val note=PregnancyDayNote(questions="Keep this separate notebook question")
        val log=CycleLog(date=day.toString(),period=true,flow="Light",selections=setOf("Fatigue"),
            observationIntensity=mapOf("Fatigue" to ObservationIntensity.STRONG),pregnancyNote=note,
            notes="Remove this daily field",pregnancyTest=HomeTestResult.NEGATIVE)
        lateinit var store: AppStore
        val open=mutableStateOf(true)
        var previous=""
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=secure.get("cycle","[]")
                secure.writeBatch(mapOf("cycle" to "[]"))
                store=AppStore(rule.activity)
                store.upsertCycle(earlier)
                store.upsertCycle(log)
                rule.activity.setContent { LilylyTheme(true) { if(open.value) DailyLogSheet(store,day,{open.value=false}) } }
            }
            val sheet=rule.onNodeWithTag("daily-cycle-log")
            sheet.performScrollToNode(hasText("Remove saved daily log"))
            rule.onNodeWithText("Remove saved daily log").performClick()
            rule.onNodeWithText("Keep daily log").performClick()
            rule.runOnIdle { assertEquals(log,AppStore(rule.activity).cycleLogs.first {it.date == log.date}) }
            rule.onNodeWithText("Remove saved daily log").performClick()
            rule.onNodeWithText("Remove daily log").performClick()
            rule.onNodeWithText("Daily cycle log").assertDoesNotExist()
            rule.runOnIdle {
                val reloaded=AppStore(rule.activity)
                val notesOnly=reloaded.cycleLogs.first {it.date == log.date}
                assertEquals(CycleLog(id=log.id,date=log.date,pregnancyNote=note),notesOnly)
                assertFalse(notesOnly.hasDailyCycleContent())
                assertEquals(earlier,reloaded.cycleLogs.first {it.date == earlier.date})
                reloaded.removeDailyCycleLog(earlier.date)
                assertEquals(listOf(notesOnly),AppStore(rule.activity).cycleLogs.toList())
            }
        } finally {
            rule.runOnUiThread { if(previous.isNotEmpty()) SecurePreferences(rule.activity).writeBatch(mapOf("cycle" to previous)) }
        }
    }
}
