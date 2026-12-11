package com.lilyly.app

import org.json.JSONObject

internal enum class ReaderType(val label: String) { SERIF("Serif"), CLEAR("Clear type"), MONO("Monospace") }
internal enum class ReaderSpacing(val label: String, val multiplier: Float) {
    COMPACT("Compact", 1.35f), STANDARD("Standard", 1.55f), ROOMY("Roomy", 1.9f)
}

internal data class ReaderAppearance(
    val size: Int = 19,
    val type: ReaderType = ReaderType.SERIF,
    val spacing: ReaderSpacing = ReaderSpacing.STANDARD
) {
    fun toJson() = JSONObject().put("size",size).put("type",type.name).put("spacing",spacing.name)
}

internal fun readReaderAppearance(raw: JSONObject?): ReaderAppearance {
    if(raw==null) return ReaderAppearance()
    return ReaderAppearance(raw.optInt("size",19).coerceIn(13,35),
        ReaderType.entries.firstOrNull {it.name==raw.optString("type")} ?: ReaderType.SERIF,
        ReaderSpacing.entries.firstOrNull {it.name==raw.optString("spacing")} ?: ReaderSpacing.STANDARD)
}
