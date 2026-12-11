package com.lilyly.app

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class SymptomCatalogTest {
    @Test fun syntheticDictionaryOnlyAffectsPresentationAndSearch() {
        val language=readObservationLanguage("""{
            "format":1,
            "labels":{"Excess saliva":"Fictional varda","My own label":"Do not use"},
            "search":{"Excess saliva":"zoria"},
            "groupTitles":{"cycle:preg-digestion":"Fictional heading","sanctuary:preg-digestion":"Do not use"}
        }""")
        val group=cycleTrackingGroups.single {it.id=="preg-digestion"}
        assertEquals("Fictional heading",language.title("cycle",group))
        assertEquals(group.title,language.title("sanctuary",group))
        assertEquals("My own label",language.label("My own label"))
        assertEquals("Fictional varda",language.label("Excess saliva"))
        assertTrue(language.matches("Excess saliva","ptyalism"))
        val hits=matchingTrackingGroups(cycleTrackingGroups,"zoria","cycle",language)
        assertTrue(hits.isNotEmpty())
        assertEquals(setOf("Excess saliva"),hits.flatMap {it.choices}.toSet())
        assertEquals(group.choices,matchingTrackingGroups(listOf(group),"Fictional heading","cycle",language).single().choices)
        assertEquals(ObservationLanguage(),readObservationLanguage("""{"format":2}"""))
        assertEquals(listOf("pt-br","pt"),observationLanguageTags(java.util.Locale.forLanguageTag("pt-BR")))
    }
    @Test fun reorderedAndPartialSearchFindsLabelsAndAliases() {
        assertTrue(matchesObservation("Itchy palms or soles","soles itchy"))
        assertTrue(matchesObservation("Caesarean scar pain","scar cesarean"))
        assertTrue(matchesObservation("Baby moving less than usual","mov foetal"))
        assertFalse(matchesObservation("Baby moving less than usual","fetal unusual spotting"))
    }
    @Test fun recentsUseOnlySavedLabelsOnOrBeforeTheReferenceDay() {
        val day=java.time.LocalDate.of(2026,12,11)
        val entries=listOf(
            day.plusDays(1) to setOf("Future"),
            day.minusDays(29) to setOf("Last in range"),
            day.minusDays(30) to setOf("Older"),
            day.minusDays(1) to setOf("My own words",""),
            day.minusDays(2) to setOf("My own words","Fatigue")
        )
        assertEquals(listOf("My own words","Fatigue","Last in range"),recentObservationLabels(entries,day))
        assertEquals(listOf("My own words","Fatigue"),recentObservationLabels(entries,day,limit=2))
    }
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

    @Test fun distinctLifeStagesAndSearchAliasesPreserveCanonicalLabels() {
        fun lookup(query: String)=matchingTrackingGroups(cycleTrackingGroups,query).flatMap {it.choices}.toSet()
        assertTrue("Excess saliva" in lookup("ptyalism"))
        assertTrue("Vulval itching" in lookup("vulvar itching"))
        assertTrue("Diarrhea" in lookup("diarrhoea"))
        assertTrue("Hot flushes" in lookup("hot flashes"))
        assertTrue("Caesarean scar pain" in lookup("C-section"))
        assertTrue("Baby moving less than usual" in lookup("reduced fetal movement"))
        assertTrue("Itchy palms or soles" in lookup("cholestasis"))
        assertTrue("Haemorrhoids" in lookup("hemorrhoids"))
        assertTrue("Bleeding after menopause" in lookup("postmenopausal bleeding"))
        assertTrue(reproductiveTrackingGroups.size>=25)
    }

    @Test fun selectedWarningShowsCareNotDiagnosisAndRoutineObservationsAreNotAlarms() {
        assertTrue(reproductiveCareMessages(setOf("Excess saliva","Tingling fingers at night"),true).isEmpty())
        assertTrue(reproductiveCareMessages(setOf("Baby moving less than usual"),false).single().contains("Don’t wait"))
        assertTrue(reproductiveCareMessages(setOf("Bleeding after menopause"),false).single().contains("even if it happens only once"))
        assertTrue(reproductiveCareMessages(setOf("Spotting"),true).single().contains("even without a positive test"))
        assertTrue(reproductiveCareMessages(setOf("Spotting"),false).isEmpty())
        assertTrue(reproductiveCareMessages(setOf("New confusion after birth"),false).single().contains("urgent medical help"))
    }
}
