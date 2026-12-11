package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject

internal val observationPinCatalogs = setOf("cycle", "sanctuary")
internal const val maxObservationPins = 64

internal fun validObservationPin(label: String) =
    label.isNotBlank() && label.length <= 240 && label.none(Char::isISOControl)

internal fun readObservationPins(raw: JSONObject?): Map<String,List<String>> =
    observationPinCatalogs.mapNotNull { catalog ->
        val list = raw?.optJSONArray(catalog) ?: return@mapNotNull null
        catalog to (0 until minOf(list.length(),1024)).asSequence()
            .mapNotNull { list.opt(it) as? String }.filter(::validObservationPin)
            .distinct().take(maxObservationPins).toList()
    }.toMap()

internal fun observationPinsJson(pins: Map<String,List<String>>): JSONObject = JSONObject().apply {
    pins.forEach { (catalog, labels) -> if (catalog in observationPinCatalogs) put(catalog,JSONArray(labels)) }
}
