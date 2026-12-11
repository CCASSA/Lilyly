package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ObservationPinsTest {
    @Test fun readsOnlyAllowedCatalogsAndKeepsOrderWithoutDuplicateOrMalformedLabels() {
        val raw=JSONObject().put("cycle",JSONArray(listOf("Fatigue","My own words","Fatigue",42,"","\u0000invalid")))
            .put("sanctuary",JSONArray(listOf("Calm"))).put("unknown",JSONArray(listOf("Ignored")))
        val result=readObservationPins(raw)
        assertEquals(mapOf("cycle" to listOf("Fatigue","My own words"),"sanctuary" to listOf("Calm")),result)
        assertEquals(result,readObservationPins(observationPinsJson(result)))
        assertEquals(emptyMap<String,List<String>>(),readObservationPins(null))
    }

    @Test fun currentEmptyCatalogIsPreservedWhileMissingCatalogCanBeRestored() {
        val incoming=JSONObject().put("observationPins",observationPinsJson(mapOf("cycle" to listOf("Fatigue"),"sanctuary" to listOf("Calm"))))
        val local=JSONObject().put("observationPins",observationPinsJson(mapOf("cycle" to emptyList())))
        val result=mergeSnapshots(mapOf("settings" to local.toString()),mapOf("settings" to incoming.toString()))
        assertEquals(mapOf("cycle" to emptyList(),"sanctuary" to listOf("Calm")),readObservationPins(JSONObject(result.getValue("settings")).getJSONObject("observationPins")))
    }
}
