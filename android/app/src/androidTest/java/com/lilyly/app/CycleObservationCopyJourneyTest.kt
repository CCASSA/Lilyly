package com.lilyly.app

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.app.ActivityOptionsCompat
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate

class CycleObservationCopyJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun chosenCopyUsesDateWindowAndIncludesRatingsOnlyAfterOptIn() {
        val today = LocalDate.of(2026, 12, 11)
        val earlier = today.minusDays(35)
        val fixture = listOf(
            CycleLog(date = today.toString(), selections = setOf("Fatigue", "Private other symptom"),
                observationIntensity = mapOf("Fatigue" to ObservationIntensity.MODERATE), notes = "Private diary text"),
            CycleLog(date = earlier.toString(), selections = setOf("Fatigue"))
        )
        val files = List(2) { File(rule.activity.cacheDir, "observation-copy-fixture-$it.txt").apply { delete() } }
        var launches = 0
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>,
                    input: I, options: ActivityOptionsCompat?) {
                    assertEquals("Lilyly-recorded-dates.txt", input)
                    dispatchResult(requestCode, Uri.fromFile(files[launches++]))
                }
            }
        }
        try {
            rule.runOnUiThread {
                rule.activity.setContent {
                    CompositionLocalProvider(LocalActivityResultRegistryOwner provides owner) {
                        LilylyTheme(true) { CycleObservationHistorySheet(fixture, today, {}, {}) }
                    }
                }
            }
            val history = rule.onNodeWithTag("cycle-observation-history")
            history.performScrollToNode(hasText("30 days"))
            rule.onNodeWithText("30 days").performClick()
            history.performScrollToNode(hasText("Fatigue · 1 recorded day"))
            rule.onNodeWithText("Fatigue · 1 recorded day").performClick()
            history.performScrollToNode(hasText("Export these dates"))
            val export = rule.onNodeWithText("Export these dates")
            export.performClick()
            rule.onNodeWithText("isn’t encrypted", substring = true).assertExists()
            rule.onNodeWithText("Cancel export").performClick()
            rule.runOnIdle { assertEquals(0, launches) }
            export.performClick()
            rule.onNodeWithText("Choose file location").performClick()
            rule.waitUntil(10_000) { rule.onAllNodesWithText("Symptom dates copy saved.").fetchSemanticsNodes().size == 1 }
            val plain = files[0].readText()
            assertTrue(plain.lines().contains(today.toString()))
            assertFalse(plain.contains(earlier.toString()))
            assertFalse(plain.contains("Moderate"))
            assertFalse(plain.contains("Private"))
            export.performClick()
            rule.onNodeWithText("Include intensity ratings").performClick()
            rule.onNodeWithText("Choose file location").performClick()
            rule.waitUntil(10_000) { rule.onAllNodesWithText("Symptom dates copy saved.").fetchSemanticsNodes().size == 1 }
            assertTrue(files[1].readText().lines().contains("$today · Moderate"))
            assertFalse(files[1].readText().contains("Private"))
        } finally {
            files.forEach { it.delete() }
        }
    }
}
