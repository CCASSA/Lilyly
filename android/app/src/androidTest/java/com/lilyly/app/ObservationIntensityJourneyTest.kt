package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ObservationIntensityJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun optionalRatingsArePerObservationAndOnlySavedWithTheDay() {
        val day = LocalDate.now().minusDays(1)
        var prior = ""
        lateinit var store: AppStore
        try {
            rule.runOnUiThread {
                val secure = SecurePreferences(rule.activity)
                prior = secure.get("cycle","[]")
                secure.writeBatch(mapOf("cycle" to "[]"))
                store = AppStore(rule.activity)
                store.upsertCycle(CycleLog(date=day.toString(),selections=setOf("Fatigue","My own wording"),notes="Keep my earlier note"))
                rule.activity.setContent { LilylyTheme(true) { DailyLogSheet(store,day,{}) } }
            }
            val sheet = rule.onNodeWithTag("daily-cycle-log")
            sheet.performScrollToNode(hasText("Rate symptom intensity (optional)"))
            rule.onNodeWithText("Rate symptom intensity (optional)").performClick()
            sheet.performScrollToNode(hasText("Fatigue · Not rated"))
            rule.onNodeWithText("Fatigue · Not rated").performClick()
            val moderate = hasContentDescription("Fatigue: Moderate")
            sheet.performScrollToNode(moderate)
            rule.onNode(moderate).performClick().assertIsSelected()
            sheet.performScrollToNode(hasText("My own wording · Not rated"))
            rule.onNodeWithText("My own wording · Not rated").assertIsDisplayed()
            rule.runOnIdle {assertTrue(AppStore(rule.activity).cycleLogs.single().observationIntensity.isEmpty())}
            rule.onNodeWithText("Save this day").performClick()
            rule.runOnIdle {
                val saved = AppStore(rule.activity).cycleLogs.single()
                assertEquals(mapOf("Fatigue" to ObservationIntensity.MODERATE),saved.observationIntensity)
                assertEquals("Keep my earlier note",saved.notes)
                assertEquals(setOf("Fatigue","My own wording"),saved.selections)
                assertFalse(saved.ratingsRecorded)
            }
        } finally {
            rule.runOnUiThread { if (prior.isNotEmpty()) SecurePreferences(rule.activity).writeBatch(mapOf("cycle" to prior)) }
        }
    }
}
