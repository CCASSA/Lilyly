package com.lilyly.app

import java.net.URI
import java.time.LocalDateTime

internal fun inspirationBoardName(input: String, names: List<String>, previous: String? = null): String? =
    input.trim().takeIf { candidate ->
        candidate.isNotEmpty() && candidate.length <= 60 && candidate.none { it.isISOControl() } &&
            (candidate == previous || names.none { it != previous && it.equals(candidate, ignoreCase = true) })
    }

internal fun changeInspirationBoard(entries: List<JournalEntry>, previous: String, next: String): List<JournalEntry> {
    val now = LocalDateTime.now().toString()
    return entries.map { entry ->
        if (entry.section == "Inspiration" && entry.notebook == previous) entry.copy(notebook = next, updatedAt = now)
        else entry
    }
}

fun inspirationUrl(raw:String):String? = runCatching {
    val u=URI(raw.trim())
    require(u.scheme=="https" && !u.host.isNullOrBlank() && u.userInfo==null && (u.port==-1 || u.port==443))
    u.toASCIIString()
}.getOrNull()
fun inspirationPiece(card:JournalEntry)=PagePiece(
    kind=if(card.imageUri.isNotBlank()) "photo" else "text",
    content=card.imageUri.ifBlank {listOf(card.title,card.body).filter {it.isNotBlank()}.joinToString("\n")},
    sourceUrl=inspirationUrl(card.sourceUrl).orEmpty(),sourceCredit=card.sourceCredit,
    y=.22f,width=.65f
)
fun matchesInspiration(card:JournalEntry,query:String,collection:String,favorites:Boolean)=
    card.section=="Inspiration" && (collection.isBlank() || card.notebook==collection) && (!favorites || card.favorite) &&
    listOf(card.title,card.body,card.tags,card.notebook,card.sourceCredit).joinToString(" ").contains(query,true)
