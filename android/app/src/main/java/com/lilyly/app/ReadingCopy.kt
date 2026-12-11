package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject

fun readingCopySnapshot(entries:List<JournalEntry>):String=JSONArray(entries.map {it.toJson()}).toString()
fun readingCopyEntries(raw:String):List<JournalEntry> {
    val a=JSONArray(raw)
    return (0 until a.length()).map {JournalEntry.fromJson(a.getJSONObject(it))}
}
fun readingCopyElementText(piece:PagePiece):String = if(piece.kind=="tarot") {
    runCatching {val o=JSONObject(piece.content);listOf(o.optString("position"),o.optString("name"),if(o.optBoolean("reversed"))"Reversed" else "Upright").filter {it.isNotBlank()}.joinToString(" · ")}.getOrDefault(piece.content)
} else piece.content
fun readingCopyFilename(title:String):String=title.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"),"-").trim().take(80).ifBlank {"Lilyly-reading-copy"}+".pdf"


internal fun selectedReadingCopyEntries(entries: List<JournalEntry>, orderedIds: List<String>): List<JournalEntry> {
    val byId = entries.associateBy { it.id }
    return orderedIds.distinct().mapNotNull { byId[it] }
}

internal fun moveReadingCopyEntry(ids: List<String>, id: String, delta: Int): List<String> {
    val index=ids.indexOf(id)
    if(index<0 || delta !in listOf(-1,1) || index+delta !in ids.indices) return ids
    return ids.toMutableList().apply {
        val neighbor=this[index+delta]
        this[index+delta]=id
        this[index]=neighbor
    }
}
