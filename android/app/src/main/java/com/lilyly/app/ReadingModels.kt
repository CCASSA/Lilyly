package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.util.UUID

data class LibraryBook(
    val id: String = UUID.randomUUID().toString(), val title: String, val author: String = "",
    val format: String, val units: Int, val position: Int = 0, val favorite: Boolean = false,
    val bookmarks: Set<Int> = emptySet(), val addedAt: String = LocalDateTime.now().toString(),
    val lastReadAt: String = "", val readingSeconds: Long = 0, val completed: Boolean = false,
    val collection: String = "", val sessions: List<ReadingSession> = emptyList()
) {
    fun toJson() = JSONObject().put("id",id).put("title",title).put("author",author).put("format",format).put("units",units)
        .put("position",position).put("favorite",favorite).put("bookmarks",JSONArray(bookmarks.toList())).put("addedAt",addedAt)
        .put("lastReadAt",lastReadAt).put("readingSeconds",readingSeconds).put("completed",completed).put("collection",collection).put("sessions",JSONArray(sessions.map {it.toJson()}))
    companion object { fun fromJson(o: JSONObject): LibraryBook {
        val units = o.getInt("units").coerceAtLeast(1)
        return LibraryBook(o.getString("id"),o.getString("title"),o.optString("author"),o.getString("format"),units,
            o.optInt("position").coerceIn(0,units-1),o.optBoolean("favorite"),o.optJSONArray("bookmarks")?.let { a -> (0 until a.length()).map { a.getInt(it) }.filter { it in 0 until units }.toSet() } ?: emptySet(),
            o.optString("addedAt"),o.optString("lastReadAt"),o.optLong("readingSeconds"),o.optBoolean("completed"),o.optString("collection"),readSessions(o.optJSONArray("sessions"),units))
    } }
}
data class BookNote(val id: String = UUID.randomUUID().toString(), val bookId: String, val position: Int,
    val quote: String = "", val note: String = "", val date: String = LocalDateTime.now().toString(), val journalId: String = "",
    val highlightStart: Int = -1, val highlightEnd: Int = -1) {
    fun toJson() = JSONObject().put("id",id).put("bookId",bookId).put("position",position).put("quote",quote).put("note",note).put("date",date).put("journalId",journalId).put("highlightStart",highlightStart).put("highlightEnd",highlightEnd)
    companion object { fun fromJson(o: JSONObject) = BookNote(o.getString("id"),o.getString("bookId"),o.optInt("position"),o.optString("quote"),o.optString("note"),o.optString("date"),o.optString("journalId"),o.optInt("highlightStart",-1),o.optInt("highlightEnd",-1)) }
}
data class ReadingUnit(val title: String, val text: String, val spans: List<EpubTextSpan> = emptyList())
