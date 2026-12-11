package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CycleObservationHistoryJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun aliasSearchShowsExactDatedRatingsAndOpensOlderRecordWithoutWriting() {
        val today=LocalDate.now()
        val earlier=today.minusDays(40)
        val rows=listOf(
            CycleLog(date=today.toString(),selections=setOf("Excess saliva")),
            CycleLog(date=today.minusDays(1).toString(),notes="Independent note"),
            CycleLog(date=earlier.toString(),selections=setOf("Excess saliva","Personal wording"),
                observationIntensity=mapOf("Excess saliva" to ObservationIntensity.MODERATE))
        )
        var original=""
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                original=secure.get("cycle","[]")
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store=AppStore(rule.activity)
                rows.forEach(store::upsertCycle)
                rule.activity.setContent { LilylyTheme(true) { CycleScreen(store) } }
            }
            rule.onNodeWithTag("cycle-screen").performScrollToNode(hasText("Symptom history"))
            rule.onNodeWithText("Symptom history").performClick()
            val list=rule.onNodeWithTag("cycle-observation-history")
            list.performScrollToNode(hasText("30 days"))
            rule.onNodeWithText("30 days").performClick()
            val search=rule.onNodeWithText("Find a recorded symptom")
            search.performTextInput("ptyalism")
            search.performImeAction()
            list.performScrollToNode(hasText("Excess saliva · 1 recorded day"))
            rule.onNodeWithText("Excess saliva · 1 recorded day").assertIsDisplayed()
            list.performScrollToNode(hasText("90 days"))
            rule.onNodeWithText("90 days").performClick()
            list.performScrollToNode(hasText("Excess saliva · 2 recorded days"))
            rule.onNodeWithText("Excess saliva · 2 recorded days").performClick()
            list.performScrollToNode(hasText("Open log for $earlier"))
            rule.onNodeWithText("Moderate").assertExists()
            rule.onNodeWithText("Intensity not rated").assertExists()
            rule.onNodeWithText("Open log for $earlier").performClick()
            rule.onNodeWithText(earlier.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))).assertIsDisplayed()
            rule.runOnIdle {assertEquals(rows.associateBy {it.date},AppStore(rule.activity).cycleLogs.associateBy {it.date})}
        } finally {
            rule.runOnUiThread { if(original.isNotEmpty()) SecurePreferences(rule.activity).writeBatch(mapOf("cycle" to original)) }
        }
    }
}
