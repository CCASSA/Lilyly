package com.lilyly.app

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate

class SymptomBrowserJourneyTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun localizedCheckboxStillSavesTheOriginalObservationKey() {
        val date=LocalDate.now()
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("cycle" to secure.get("cycle","[]"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store=AppStore(rule.activity)
                store.upsertCycle(CycleLog(date=date.toString(),selections=setOf("Personal wording")))
                rule.activity.setContent {
                    val dictionary=ObservationLanguage(labels=mapOf("Bleeding gums" to "Fictional varda"),searchWords=mapOf("Bleeding gums" to "zoria"))
                    CompositionLocalProvider(LocalObservationLanguageOverride provides dictionary) {
                        LilylyTheme(true) { DailyLogSheet(store,date,{},openSymptoms=true) }
                    }
                }
            }
            val search=rule.onNodeWithText("Search symptoms or groups")
            search.performTextInput("zoria")
            search.performImeAction()
            rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Fictional varda"))
            rule.onNodeWithText("Fictional varda").assertIsOff().performClick().assertIsOn()
            rule.onNodeWithText("Selected (2)").performClick()
            rule.onNodeWithText("Personal wording").assertIsOn()
            rule.onNodeWithText("Done · 2 selected").performClick()
            rule.onNodeWithText("Save this day").performClick()
            rule.runOnUiThread {
                val saved=AppStore(rule.activity).cycleLogs.single {it.date==date.toString()}
                assertEquals(setOf("Bleeding gums","Personal wording"),saved.selections)
            }
        } finally {rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}}
    }
    @Test fun recentCycleLabelsRemainUncheckedUntilPickedAndOldLogsStayUnchanged() {
        val date=LocalDate.now().minusDays(1)
        val earlier=date.minusDays(1)
        val newer=date.plusDays(1)
        val recentLabel="My recurring observation"
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("cycle" to secure.get("cycle","[]"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store=AppStore(rule.activity)
                store.upsertCycle(CycleLog(date=earlier.toString(),selections=setOf(recentLabel)))
                store.upsertCycle(CycleLog(date=newer.toString(),selections=setOf("Newer day should not appear")))
                rule.activity.setContent { LilylyTheme(true) { DailyLogSheet(store,date,{},openSymptoms=true) } }
            }
            rule.onNodeWithText("Recently logged").performClick()
            rule.onNodeWithText("Newer day should not appear").assertDoesNotExist()
            rule.onNodeWithText(recentLabel).assertIsOff().performClick().assertIsOn()
            rule.onNodeWithText("Done · 1 selected").performClick()
            rule.runOnUiThread {assertNull(AppStore(rule.activity).cycleLogs.firstOrNull {it.date==date.toString()})}
            rule.onNodeWithText("Save this day").performClick()
            rule.runOnUiThread {
                val logs=AppStore(rule.activity).cycleLogs.associateBy {it.date}
                assertEquals(setOf(recentLabel),logs.getValue(date.toString()).selections)
                assertEquals(setOf(recentLabel),logs.getValue(earlier.toString()).selections)
            }
        } finally {rule.runOnUiThread { if(previous.isNotEmpty()) SecurePreferences(rule.activity).writeBatch(previous) }}
    }
    @Test fun largeTextKeepsSearchCheckboxAndDoneUsable() {
        rule.runOnUiThread {
            rule.activity.setContent {
                val original = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(original.density, fontScale = 2f)) {
                    LilylyTheme(true) { SanctuaryScreen(AppStore(rule.activity)) }
                }
            }
        }
        rule.onNodeWithTag("sanctuary-check-in").performScrollToNode(hasText("Browse symptoms · 0 selected"))
        rule.onNodeWithText("Browse symptoms · 0 selected").performClick()
        val search = rule.onNodeWithText("Search symptoms or groups")
        search.performTextInput("OCD")
        search.performImeAction()
        val label = "Mental reviewing"
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText(label))
        rule.onNodeWithText(label).assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox)).performClick()
        rule.onNodeWithText("Done · 1 selected").assertIsDisplayed().performClick()
        rule.onNodeWithTag("sanctuary-check-in").performScrollToNode(hasText("Browse symptoms · 1 selected"))
        rule.onNodeWithText("Browse symptoms · 1 selected").assertIsDisplayed()
    }
    @Test fun mentalSearchCustomLabelsAndMultipleConditionsPersist() {
        rule.runOnUiThread { rule.activity.setContent { LilylyTheme(true) { SanctuaryScreen(AppStore(rule.activity)) } } }
        rule.onNodeWithText("Browse symptoms · 0 selected").performClick()
        rule.onNodeWithText("Search symptoms or groups").performTextInput("OCD")
        screenshot("symptoms-ocd.png")
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Mental reviewing"))
        rule.onNodeWithText("Mental reviewing").performClick()
        rule.onNodeWithText("Search symptoms or groups").performTextReplacement("MDD")
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Moving or speaking slowly"))
        rule.onNodeWithText("Moving or speaking slowly").performClick()
        rule.onNodeWithContentDescription("Clear symptom search").performClick()
        rule.onNodeWithText("Selected (2)").performClick()
        rule.onNodeWithText("Mental reviewing").assertIsDisplayed()
        rule.onNodeWithText("Moving or speaking slowly").assertIsDisplayed()
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Add your own observation"))
        rule.onNodeWithText("Add your own observation").performClick()
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Custom observation"))
        rule.onNodeWithText("Custom observation").performTextInput("My personal observation")
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasTestTag("save-custom-observation"))
        rule.onNodeWithTag("save-custom-observation").assertIsDisplayed().assertIsEnabled()
            .performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Done · 3 selected").assertIsDisplayed().performClick()
        rule.onNodeWithText("Save check-in").performClick()
        rule.runOnIdle {
            assertTrue(AppStore(rule.activity).mentalCheckIns.any { it.feelings.containsAll(setOf("Mental reviewing", "Moving or speaking slowly", "My personal observation")) })
        }
    }
    @Test fun historicalCycleEditPreservesOriginalFieldsAndUnknownTags() {
        val day = LocalDate.now().minusDays(1)
        lateinit var initialContraception: String
        rule.runOnUiThread {
            val store = AppStore(rule.activity)
            initialContraception = store.cyclePreferences.contraception
            store.upsertCycle(CycleLog(date = day.toString(), period = true, flow = "Heavy", notes = "Earlier entry", selections = setOf("My earlier label")))
            rule.activity.setContent { LilylyTheme(true) { DailyLogSheet(store, day, {}) } }
        }
        rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Browse symptoms · 1 selected"))
        rule.onNodeWithText("Browse symptoms · 1 selected").performClick()
        rule.onNodeWithText("Search symptoms or groups").performTextInput("Endometriosis")
        screenshot("symptoms-endo.png")
        rule.onNodeWithTag("symptom-browser").performScrollToNode(hasText("Pain passing stool"))
        rule.onNodeWithText("Pain passing stool").performClick()
        rule.onNodeWithText("Done · 2 selected").performClick()
        val contraception = "Contraception on this date · Not recorded"
        rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText(contraception))
        rule.onNodeWithText(contraception).performClick()
        rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Hormonal"))
        rule.onNodeWithText("Hormonal").performClick()
        rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasText("Home test results"))
        rule.onNodeWithText("Home test results").performClick()
        rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasContentDescription("Pregnancy test: Unclear / invalid"))
        rule.onNodeWithContentDescription("Pregnancy test: Unclear / invalid").performClick()
        rule.onNodeWithTag("daily-cycle-log").performScrollToNode(hasContentDescription("Ovulation test: Negative"))
        rule.onNodeWithContentDescription("Ovulation test: Negative").performClick()
        rule.onNodeWithText("Save this day").performClick()
        rule.runOnIdle {
            val saved = AppStore(rule.activity).cycleLogs.single { it.date == day.toString() }
            assertEquals("Earlier entry", saved.notes)
            assertEquals("Heavy", saved.flow)
            assertTrue(saved.period)
            assertEquals(CycleContraception.HORMONAL, saved.contraceptionOnDate)
            assertEquals(HomeTestResult.UNCLEAR, saved.pregnancyTest)
            assertEquals(HomeTestResult.NEGATIVE, saved.ovulationTest)
            assertEquals(initialContraception, AppStore(rule.activity).cyclePreferences.contraception)
            assertEquals(setOf("My earlier label", "Pain passing stool"), saved.selections)
        }
    }

    @Test fun pregnancyShortcutUsesSharedChecklistAndKeepsEarlierObservations() {
        val day=LocalDate.now()
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("cycle" to secure.get("cycle","[]"),"settings" to secure.get("settings","{}"))
                secure.writeBatch(mapOf("cycle" to "[]"))
                val store=AppStore(rule.activity)
                store.updateCyclePreferences(CyclePreferences(mode="Pregnancy"))
                store.upsertCycle(CycleLog(date=day.toString(),notes="Earlier day notes",selections=setOf("My own previous words")))
                rule.activity.setContent {LilylyTheme(true) {CycleScreen(store)}}
            }
            rule.onNodeWithTag("cycle-screen").performScrollToNode(hasText("Open pregnancy notebook"))
            rule.onNodeWithText("Open pregnancy notebook").performClick()
            rule.onNodeWithText("Log pregnancy symptoms").performClick()
            val search=rule.onNodeWithText("Search symptoms or groups")
            val browser=rule.onNodeWithTag("symptom-browser")
            search.performTextInput("ptyalism")
            search.performImeAction()
            browser.performScrollToNode(hasText("Excess saliva"))
            rule.onAllNodesWithText("Excess saliva").onFirst().performClick()
            search.performTextReplacement("reduced fetal movement")
            search.performImeAction()
            browser.performScrollToNode(hasText("Baby moving less than usual"))
            rule.onAllNodesWithText("Baby moving less than usual").onFirst().performClick()
            rule.onNodeWithTag("reproductive-care-dialog").assertIsDisplayed()
            rule.onNodeWithText("contact your maternity team",substring=true).assertIsDisplayed()
            rule.onNodeWithText("Back to checklist").performClick()
            rule.onNodeWithText("View care guidance").assertIsDisplayed().performClick()
            rule.onNodeWithText("contact your maternity team",substring=true).assertIsDisplayed()
            rule.onNodeWithText("Back to checklist").performClick()
            rule.onNodeWithText("Done · 3 selected").performClick()
            rule.onNodeWithText("Save this day").performClick()
            rule.runOnUiThread {
                val reloaded=AppStore(rule.activity)
                val log=reloaded.cycleLogs.single()
                assertEquals("Earlier day notes",log.notes)
                assertEquals(setOf("My own previous words","Excess saliva","Baby moving less than usual"),log.selections)
                assertEquals("Pregnancy",reloaded.cyclePreferences.mode)
            }
        } finally {
            rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}
        }
    }
    @Test fun careGuidanceShowsWithoutScrollingAfterSelectingAtLargeTextButNotAfterPinning() {
        val day = LocalDate.now()
        var previous=emptyMap<String,String>()
        try {
            rule.runOnUiThread {
                val secure=SecurePreferences(rule.activity)
                previous=mapOf("cycle" to secure.get("cycle","[]"),"settings" to secure.get("settings","{}"))
                secure.writeBatch(mapOf("cycle" to "[]","settings" to "{}"))
                val store=AppStore(rule.activity)
                store.updateCyclePreferences(CyclePreferences(mode="Pregnancy"))
                rule.activity.setContent {
                    val normal=LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(normal.density, fontScale=2f)) {
                        LilylyTheme(true) { DailyLogSheet(store,day,{},openSymptoms=true) }
                    }
                }
            }
            val search = rule.onNodeWithText("Search symptoms or groups")
            val browser = rule.onNodeWithTag("symptom-browser")
            val careDialog = rule.onNodeWithTag("reproductive-care-dialog")
            search.performTextInput("ptyalism")
            search.performImeAction()
            browser.performScrollToNode(hasText("Excess saliva"))
            rule.onAllNodesWithText("Excess saliva").onFirst().performClick()
            careDialog.assertDoesNotExist()
            search.performTextReplacement("reduced fetal movement")
            search.performImeAction()
            val label = "Baby moving less than usual"
            browser.performScrollToNode(hasContentDescription("Pin $label"))
            rule.onAllNodesWithContentDescription("Pin $label").onFirst().performClick()
            careDialog.assertDoesNotExist()
            rule.onAllNodesWithText(label).onFirst().assertIsOff().performClick()
            // No scrolling, search or tab changes after the selection.
            careDialog.assertIsDisplayed()
            rule.onNodeWithText("contact your maternity team",substring=true).assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion,LiveRegionMode.Polite))
            rule.onNodeWithText("Back to checklist").assertIsDisplayed().performClick()
            rule.onNodeWithText("View care guidance").assertIsDisplayed()
            rule.runOnIdle { assertTrue(AppStore(rule.activity).cycleLogs.isEmpty()) }
        } finally {
            rule.runOnUiThread {if(previous.isNotEmpty())SecurePreferences(rule.activity).writeBatch(previous)}
        }
    }
    private fun screenshot(name: String) {
        rule.waitForIdle()
        val image = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        File(rule.activity.filesDir, name).outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
