package com.lilyly.app

import org.json.JSONObject

/** A user's own description of one observation, never a calculated severity. */
enum class ObservationIntensity(val label: String) {
    MILD("Mild"), MODERATE("Moderate"), STRONG("Strong");
}

internal fun readObservationIntensity(part: JSONObject?, selected: Set<String>): Map<String, ObservationIntensity> =
    selected.mapNotNull { label ->
        val stored = part?.opt(label) as? String
        ObservationIntensity.entries.firstOrNull { it.name == stored }?.let { label to it }
    }.toMap()

internal fun CycleLog.observationLabels(display: (String) -> String = { it }): List<String> =
    selections.sortedBy(display).map { canonical ->
        val label = display(canonical)
        observationIntensity[canonical]?.let { "$label (${it.label})" } ?: label
    }

internal fun CycleLog.rateObservation(label: String, intensity: ObservationIntensity?): CycleLog =
    if (label !in selections) this else copy(observationIntensity = if (intensity == null)
        observationIntensity - label else observationIntensity + (label to intensity))
