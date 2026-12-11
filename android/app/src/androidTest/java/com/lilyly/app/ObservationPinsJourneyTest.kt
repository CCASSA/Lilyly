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
class ObservationPinsJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun pinCustomObservationIsPrivatePersistentAndDoesNotLogIt() {
        val today=LocalDate.now()
        val earlier=today.minusDays(42)
        val label="My one-off words"
        var previous=emptyMap<String,String>()
        fun show(open: Boolean = true) {
            rule.runOnUiThread {
                val reloaded=AppStore(rule.activity)
                rule.activity.setContent { LilylyTheme(true) { DailyLogSheet(reloaded,today,{},openSymptoms=open) } }
            }
        }
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("cycle" to secure.get("cycle","[]"),"settings" to secure.get("settings","{}"))
                secure.writeBatch(mapOf("cycle" to "[]","settings" to "{}"))
                AppStore(rule.activity).upsertCycle(CycleLog(date=earlier.toString(),selections=setOf(label)))
            }
            show()
            val search=rule.onNodeWithText("Search symptoms or groups")
            search.performTextInput("one-off")
            search.performImeAction()
            val list=rule.onNodeWithTag("symptom-browser")
            list.performScrollToNode(hasContentDescription("Pin $label"))
            rule.onNodeWithContentDescription("Pin $label").performClick()
            rule.onNodeWithText(label).assertIsOff()
            rule.onNodeWithText("Done · 0 selected").performClick()
            rule.runOnIdle {
                val reloaded=AppStore(rule.activity)
                assertEquals(listOf(label),reloaded.pinnedObservations("cycle"))
                assertTrue(reloaded.pinnedObservations("sanctuary").isEmpty())
                assertEquals(earlier.toString(),reloaded.cycleLogs.single().date)
            }
            rule.activityRule.scenario.recreate()
            show(open=false)
            rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Browse symptoms · 0 selected"))
            rule.onNodeWithText("Browse symptoms · 0 selected").performClick()
            rule.onNodeWithText("Pinned").assertIsDisplayed().performClick()
            list.performScrollToNode(hasContentDescription("Unpin $label"))
            rule.onNodeWithText(label).assertIsOff()
            rule.onNodeWithContentDescription("Unpin $label").performClick()
            rule.onNodeWithText("Done · 0 selected").assertIsDisplayed()
            rule.runOnIdle {
                val reloaded=AppStore(rule.activity)
                assertTrue(reloaded.pinnedObservations("cycle").isEmpty())
                assertEquals(setOf(label),reloaded.cycleLogs.single().selections)
            }
        } finally {
            rule.runOnUiThread { if(previous.isNotEmpty()) SecurePreferences(rule.activity).writeBatch(previous) }
        }
    }
}
