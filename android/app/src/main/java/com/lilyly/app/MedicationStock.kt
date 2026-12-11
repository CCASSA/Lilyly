package com.lilyly.app

import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject

enum class StockUpdate(val label: String) { COUNT("Manual count"), REFILL("Refill"), CLEARED("Count cleared") }

data class MedicationStockEntry(val recordedAt: String, val count: Int, val update: StockUpdate) {
    fun toJson() = JSONObject().put("at",recordedAt).put("count",count).put("update",update.name)
}

internal fun readStockHistory(raw: JSONArray?): List<MedicationStockEntry> {
    if(raw==null)return emptyList()
    return (0 until raw.length()).mapNotNull { index ->
        val row=raw.optJSONObject(index) ?: return@mapNotNull null
        val at=row.optString("at")
        val count=row.optInt("count",Int.MIN_VALUE)
        val update=StockUpdate.entries.firstOrNull { it.name==row.optString("update") } ?: return@mapNotNull null
        if(runCatching {LocalDateTime.parse(at)}.isFailure ||
            !(count in 0..100000 && update!=StockUpdate.CLEARED || count== -1 && update==StockUpdate.CLEARED)) return@mapNotNull null
        MedicationStockEntry(at,count,update)
    }
}

/** A count is always supplied by the user, never derived from a schedule or dose. */
internal fun recordStock(med: Medication, count: Int, update: StockUpdate, at: LocalDateTime = LocalDateTime.now()): Medication {
    require(count in 0..100000 && update!=StockUpdate.CLEARED || count== -1 && update==StockUpdate.CLEARED)
    return med.copy(remaining=count,stockHistory=med.stockHistory+MedicationStockEntry(at.toString(),count,update))
}
