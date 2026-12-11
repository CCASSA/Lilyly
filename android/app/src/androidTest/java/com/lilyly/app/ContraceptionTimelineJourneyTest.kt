package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContraceptionTimelineJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun startAndStopRecordsStayDatedWithoutChangingPredictionSettings() {
        val today = LocalDate.now()
        val todayText = today.toString()
        val previous = today.minusDays(20)
        val earlier = CycleLog(date=previous.toString(), methodChanges=listOf(
            DatedMethodChange(ContraceptionMethod.RING, ContraceptionChange.STARTED)
        ))
        var old = "[]"
        lateinit var prefs: CyclePreferences
        try {
            rule.runOnUiThread {
                val secure = SecurePreferences(rule.activity)
                old=secure.snapshot()["cycle"] ?: "[]"
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store = AppStore(rule.activity)
                prefs=store.cyclePreferences
                store.upsertCycle(earlier)
                store.upsertCycle(CycleLog(date=todayText, notes="Existing body journal note"))
                rule.activity.setContent { MaterialTheme { CycleScreen(store) } }
            }
            rule.onNodeWithText("Contraception timeline").performClick()
            rule.onNodeWithText("Ring · Started").assertExists()
            rule.onNodeWithText("Record a change today").performClick()
            rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Method · Pill"))
            rule.onNodeWithText("Method · Pill").performClick()
            rule.onNodeWithText("Ring",substring=false).performClick()
            rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Change · Started"))
            rule.onNodeWithText("Change · Started").performClick()
            rule.onNodeWithText("Stopped",substring=false).performClick()
            rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Add method change"))
            rule.onNodeWithText("Add method change").performClick()
            rule.onNodeWithText("Save this day").performClick()
            rule.onNodeWithText("Contraception timeline").performClick()
            rule.onNodeWithText("Ring · Stopped").assertExists()
            rule.runOnUiThread {
                val reopened = AppStore(rule.activity)
                assertEquals(prefs,reopened.cyclePreferences)
                val rows = contraceptionTimeline(reopened.cycleLogs)
                assertEquals(listOf(today,previous),rows.map { it.first })
                assertEquals("Existing body journal note", rows.first().second.notes)
                assertEquals(listOf(DatedMethodChange(ContraceptionMethod.RING,ContraceptionChange.STOPPED)),rows.first().second.methodChanges)
                assertTrue(CycleLog.fromJson(JSONObject("""{"date":"$todayText"}""")).methodChanges.isEmpty())
            }
        } finally {
            rule.runOnUiThread { SecurePreferences(rule.activity).writeBatch(mapOf("cycle" to old)) }
        }
    }
}
