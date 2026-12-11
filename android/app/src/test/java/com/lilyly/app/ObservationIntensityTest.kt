package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ObservationIntensityTest {
    @Test fun omittedOrUnknownRatingsDoNotInventIntensity() {
        val row = CycleLog(selections=setOf("Fatigue","Personal words"),notes="Keep this")
        val legacy = row.toJson().apply { remove("observationIntensity") }
        assertEquals(row,CycleLog.fromJson(legacy))
        legacy.put("observationIntensity", JSONObject().put("Fatigue","UNKNOWN").put("Removed","STRONG").put("Personal words","MODERATE"))
        val loaded = CycleLog.fromJson(legacy)
        assertEquals(mapOf("Personal words" to ObservationIntensity.MODERATE),loaded.observationIntensity)
        assertEquals(listOf("Fatigue","My translated words (Moderate)"),
            loaded.observationLabels { if(it == "Personal words") "My translated words" else it })
    }

    @Test fun ratingsFollowTheSelectedLabelThroughBackupAndRemoval() {
        val day = CycleLog(date="2026-11-05",selections=setOf("Fatigue","Personal words"),notes="Keep this")
            .rateObservation("Fatigue",ObservationIntensity.STRONG)
        assertEquals(day,day.rateObservation("Not selected",ObservationIntensity.MILD))
        val snapshot = mapOf("cycle" to JSONArray(listOf(day.toJson())).toString())
        val merged = mergeSnapshots(emptyMap(),snapshot)
        assertEquals(day,CycleLog.fromJson(JSONArray(merged.getValue("cycle")).getJSONObject(0)))
        assertEquals(emptyMap<String,ObservationIntensity>(),day.rateObservation("Fatigue",null).observationIntensity)
        val unchecked = CycleLog.fromJson(day.copy(selections=setOf("Personal words")).toJson())
        assertEquals(emptyMap<String,ObservationIntensity>(),unchecked.observationIntensity)
        assertEquals("Keep this",unchecked.notes)
    }
}
