package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedicationStockJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()

    @Test fun manualRefillThenRecountKeepsDoseAndExistingLog() {
        val prior=Medication.fromJson(JSONObject("""{"id":"stock-fixture","name":"Stock fixture","dose":"As recorded","remaining":2,"time":"08:00","refillAt":5,"scheduleDays":[1,3,5]}"""))
        val log=MedicationLog(id="dose-fixture",medicationId=prior.id,status="Taken")
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=listOf("medications","medicationLogs").associateWith {secure.get(it,"[]")}
                secure.writeBatch(mapOf("medications" to JSONArray(listOf(prior.toJson())).toString(),
                    "medicationLogs" to JSONArray(listOf(log.toJson())).toString()))
                val store=AppStore(rule.activity)
                rule.activity.setContent {MaterialTheme {MedicationTab(store)}}
            }
            val cabinet=rule.onNodeWithTag("medication-cabinet")
            val button=hasTestTag("stock-${prior.id}")
            cabinet.performScrollToNode(button)
            rule.onNode(button).performClick()
            rule.onNodeWithText("Save count").assertIsNotEnabled()
            rule.onNodeWithText("Total doses counted").performTextReplacement("24")
            rule.onNodeWithText("Refill",substring=false).performClick()
            rule.onNodeWithText("Save count").performClick()
            cabinet.performScrollToNode(button)
            rule.onNode(button).performClick()
            rule.onNodeWithText("Total doses counted").performTextReplacement("21")
            rule.onNodeWithText("Save count").performClick()
            cabinet.performScrollToNode(button)
            rule.onNode(button).performClick()
            val history=rule.onNodeWithTag("stock-history")
            history.performScrollToNode(hasText("Refill · 24 doses",substring=true))
            rule.onNodeWithText("Manual count · 21 doses",substring=true).assertExists()
            rule.onNodeWithText("Close").performClick()
            rule.runOnUiThread {
                val reloaded=AppStore(rule.activity)
                val medication=reloaded.medications.single()
                assertEquals(21,medication.remaining)
                assertEquals(prior.dose,medication.dose)
                assertEquals(prior.scheduleDays,medication.scheduleDays)
                assertEquals(prior.time,medication.time)
                assertEquals(listOf(StockUpdate.REFILL,StockUpdate.COUNT),medication.stockHistory.map {it.update})
                assertEquals(listOf(24,21),medication.stockHistory.map {it.count})
                assertEquals(log,reloaded.medicationLogs.single())
                assertTrue(prior.stockHistory.isEmpty())
            }
        } finally {
            rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}
        }
    }
}
