package com.lilyly.app

import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FertilityRecordsJourneyTest {
    @get:Rule val rule=createAndroidComposeRule<MainActivity>()
    @Test fun sparseHistoryHidesPhaseHintsButKeepsTheLogReachable() {
        val today=LocalDate.now()
        val start=today.minusDays(13).toString()
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("settings" to secure.get("settings","{}"),"cycle" to secure.get("cycle","[]"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store=AppStore(rule.activity)
                store.upsertCycle(CycleLog(date=start,period=true))
                store.updateCyclePreferences(CyclePreferences(mode="Trying to conceive"))
                rule.activity.setContent {MaterialTheme {CycleScreen(store)}}
            }
            val garden=rule.onNodeWithTag("cycle-screen")
            garden.performScrollToNode(hasText("Lilyly waits for three completed cycle intervals",substring=true))
            rule.onNodeWithText("Day 14 · Phase not estimated").assertExists()
            rule.onNodeWithText("Estimated phases").assertDoesNotExist()
            garden.performScrollToNode(hasContentDescription(today.toString(),substring=true).and(hasContentDescription("Open daily log",substring=true)))
            val day=hasContentDescription(today.toString(),substring=true).and(hasContentDescription("Open daily log",substring=true))
            rule.onNode(day).assert(!hasContentDescription("estimated ovulation",substring=true)).performClick()
            rule.onNodeWithText("Daily cycle log").assertIsDisplayed()
            rule.runOnUiThread {assertEquals(start,AppStore(rule.activity).cycleLogs.single().date)}
        } finally {rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}}
    }

    @Test fun showsOnlyLoggedReadingsAndOpensTheMatchingDay() {
        val today=LocalDate.now()
        val month=YearMonth.from(today)
        val prior=month.minusMonths(1).atDay(12).toString()
        val rows=listOf(
            CycleLog(date=today.toString(),wakingTemperature="36.55",ovulationTest=HomeTestResult.UNCLEAR),
            CycleLog(date=today.minusDays(3).toString(), notes="No temperature or test"),
            CycleLog(date=prior,pregnancyTest=HomeTestResult.NEGATIVE)
        )
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("settings" to secure.get("settings","{}"), "cycle" to secure.get("cycle","[]"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store=AppStore(rule.activity)
                rows.forEach {store.upsertCycle(it)}
                store.updateCyclePreferences(CyclePreferences(mode="Trying to conceive"))
                rule.activity.setContent {MaterialTheme {CycleScreen(store)}}
            }
            rule.onNodeWithText("Temperatures & tests").performClick()
            val list=rule.onNodeWithTag("fertility-records")
            list.performScrollToNode(hasText("Waking temperature · 36.55 °C"))
            rule.onNodeWithText("Ovulation test · Unclear / invalid").assertExists()
            list.performScrollToNode(hasText("Home tests"))
            rule.onNodeWithText("Home tests").performClick()
            rule.onNodeWithText("Waking temperature · 36.55 °C").assertDoesNotExist()
            list.performScrollToNode(hasText("Earlier month"))
            rule.onNodeWithText("Earlier month").performClick()
            list.performScrollToNode(hasText("Pregnancy test · Negative"))
            rule.onNodeWithText("Pregnancy test · Negative").assertExists()
            list.performScrollToNode(hasText("Open log for $prior"))
            rule.onNodeWithText("Open log for $prior").performClick()
            rule.onNodeWithText("Daily cycle log").assertIsDisplayed()
            rule.onNodeWithContentDescription("Pregnancy test: Negative").assertIsDisplayed().assertIsSelected()
            rule.runOnUiThread {
                val reloaded=AppStore(rule.activity)
                assertEquals("Trying to conceive",reloaded.cyclePreferences.mode)
                assertEquals(rows.associateBy {it.date},reloaded.cycleLogs.associateBy {it.date})
            }
        } finally {
            rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}
        }
    }

    @Test fun todayShortcutCanSaveTemperatureWithoutAHomeTest() {
        val today = LocalDate.now().toString()
        var previous = emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure = SecurePreferences(rule.activity)
                previous = mapOf("settings" to secure.get("settings","{}"),"cycle" to secure.get("cycle","[]"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store = AppStore(rule.activity)
                store.updateCyclePreferences(CyclePreferences(mode="Trying to conceive"))
                rule.activity.setContent { MaterialTheme { CycleScreen(store) } }
            }
            rule.onNodeWithText("Temperatures & tests").performClick()
            val history = rule.onNodeWithTag("fertility-records")
            history.performScrollToNode(hasText("Temperatures"))
            rule.onNodeWithText("Temperatures").performClick()
            history.performScrollToNode(hasTestTag("fertility-history-log-today"))
            rule.onNodeWithTag("fertility-history-log-today").assertIsDisplayed().performClick()
            rule.onNodeWithText("Waking temperature (°C)").assertIsDisplayed().performTextInput("36.52")
            rule.runOnUiThread {
                assertNull(AppStore(rule.activity).cycleLogs.firstOrNull { it.date == today })
                val window = rule.activity.window
                androidx.core.view.ViewCompat.getWindowInsetsController(window.decorView)
                    ?.hide(androidx.core.view.WindowInsetsCompat.Type.ime())
            }
            rule.waitUntil(5000) {
                var hidden = false
                rule.runOnUiThread {
                    val decor = rule.activity.window.decorView
                    hidden = androidx.core.view.ViewCompat.getRootWindowInsets(decor)
                        ?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) != true
                }
                hidden
            }
            rule.onNodeWithText("Save this day").assertIsDisplayed().performClick()
            rule.runOnIdle {
                val log = AppStore(rule.activity).cycleLogs.single()
                assertEquals(today,log.date)
                assertEquals("36.52",log.wakingTemperature)
                assertEquals(HomeTestResult.NOT_RECORDED,log.pregnancyTest)
                assertEquals(HomeTestResult.NOT_RECORDED,log.ovulationTest)
            }
        } finally {
            rule.runOnUiThread { if(previous.isNotEmpty()) SecurePreferences(rule.activity).writeBatch(previous) }
        }
    }
}
