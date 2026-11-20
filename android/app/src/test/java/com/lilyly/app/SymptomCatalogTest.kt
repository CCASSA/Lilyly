package com.lilyly.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SymptomCatalogTest {
    @Test fun searchFindsInternalCompulsionsAndConditionAbbreviations() {
        assertTrue(matchingTrackingGroups(mindTrackingGroups, "mental reviewing").single().id == "ocd")
        assertTrue(matchingTrackingGroups(mindTrackingGroups, " MDD ").single().choices.contains("Moving or speaking slowly"))
        assertTrue(matchingTrackingGroups(cycleTrackingGroups, "PCOS").single().choices.contains("Scalp hair thinning"))
        assertTrue(matchingTrackingGroups(cycleTrackingGroups, "no such observation").isEmpty())
    }
    @Test fun oldAndCustomObservationsSurviveAddingNewSymptoms() {
        val old = JSONObject("""{"id":"original","date":"2026-11-19","period":true,"flow":"Heavy","notes":"keep me","selections":["Calm","Sciatic pain","My unusual observation"]}""")
        val updated = CycleLog.fromJson(old).let { it.copy(selections = it.selections + "Pain passing stool") }
        val reloaded = CycleLog.fromJson(updated.toJson())
        assertEquals("original", reloaded.id)
        assertEquals("keep me", reloaded.notes)
        assertEquals("Heavy", reloaded.flow)
        assertTrue(reloaded.period)
        assertEquals(setOf("Calm", "Sciatic pain", "My unusual observation", "Pain passing stool"), reloaded.selections)
        val mental = MentalCheckIn.fromJson(JSONObject("""{"id":"mind-original","feelings":["Calm","My wording"],"notes":"old note","detailedRatings":false}"""))
        val saved = MentalCheckIn.fromJson(mental.copy(feelings = mental.feelings + "Mental reviewing").toJson())
        assertEquals("mind-original", saved.id)
        assertEquals("old note", saved.notes)
        assertFalse(saved.detailedRatings)
        assertEquals(setOf("Calm", "My wording", "Mental reviewing"), saved.feelings)
    }
    @Test fun groupsHaveUniqueKeysAndNoDuplicateOptionsWithinAGroup() {
        listOf(cycleTrackingGroups, mindTrackingGroups).forEach { groups ->
            assertEquals(groups.size, groups.map { it.id }.toSet().size)
            groups.forEach { group ->
                assertTrue(group.choices.all { it.isNotBlank() })
                assertEquals(group.title, group.choices.size, group.choices.toSet().size)
            }
        }
    }
    @Test fun sharedSymptomsAreOneObservationNotOnePerCondition() {
        val choices = mindTrackingGroups.filter { it.id in setOf("mdd", "gad", "trauma") }.flatMap { it.choices }.filter { it == "Irritable" }.toSet()
        assertEquals(setOf("Irritable"), choices)
    }
}
