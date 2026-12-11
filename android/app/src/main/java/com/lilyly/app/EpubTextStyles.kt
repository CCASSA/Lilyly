package com.lilyly.app

import android.graphics.Typeface
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.text.HtmlCompat
import org.json.JSONArray
import org.json.JSONObject

enum class EpubStyle { BOLD, ITALIC, BOLD_ITALIC, UNDERLINE, MONOSPACE }
data class EpubTextSpan(val start: Int, val end: Int, val style: EpubStyle)

private val omitHtml = Regex("<(script|style|head)\\b[^>]*>.*?</\\1\\s*>",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

/** Uses the exact prior plain-text/chunk extraction. Styling is inert metadata, not live HTML. */
internal fun epubReadingUnits(chapter: EpubPackage.Chapter): List<ReadingUnit> {
    val spanned = HtmlCompat.fromHtml(chapter.html.replace(omitHtml, ""), HtmlCompat.FROM_HTML_MODE_LEGACY)
    val raw = spanned.toString()
    val text = raw.trim()
    if (text.isBlank()) return emptyList()
    val trimStart = raw.indexOfFirst { !it.isWhitespace() }
    val spans = spanned.getSpans(0, spanned.length, Any::class.java).asSequence().mapNotNull { span ->
        val style = when (span) {
            is StyleSpan -> when (span.style) {
                Typeface.BOLD -> EpubStyle.BOLD
                Typeface.ITALIC -> EpubStyle.ITALIC
                Typeface.BOLD_ITALIC -> EpubStyle.BOLD_ITALIC
                else -> null
            }
            is UnderlineSpan -> EpubStyle.UNDERLINE
            is TypefaceSpan -> EpubStyle.MONOSPACE.takeIf { span.family == "monospace" }
            else -> null
        } ?: return@mapNotNull null
        val a = (spanned.getSpanStart(span) - trimStart).coerceIn(0, text.length)
        val b = (spanned.getSpanEnd(span) - trimStart).coerceIn(0, text.length)
        if (b > a) EpubTextSpan(a,b,style) else null
    }.take(30_000).toList()
    return text.chunked(6000).mapIndexed { i, part ->
        val a = i*6000
        ReadingUnit(if (i == 0) chapter.title else "${chapter.title} · continued", part, clipEpubSpans(spans, a, a+part.length))
    }
}

internal fun clipEpubSpans(spans: List<EpubTextSpan>, start: Int, end: Int): List<EpubTextSpan> =
    spans.asSequence().filter { it.start < end && it.end > start }.take(2048).map {
        it.copy(start=maxOf(it.start,start)-start,end=minOf(it.end,end)-start)
    }.toList()

internal data class EpubParagraph(val offset: Int, val unit: ReadingUnit)

internal fun ReadingUnit.epubParagraphs(): List<ReadingUnit> = epubParagraphSlices().map { it.unit }

internal fun ReadingUnit.epubParagraphSlices(): List<EpubParagraph> {
    val breaks = Regex("\\n\\s*\\n").findAll(text)
    val paragraphs = mutableListOf<EpubParagraph>()
    var a = 0
    fun add(b: Int) {
        val part = text.substring(a,b)
        if (part.isNotBlank()) paragraphs.add(EpubParagraph(a,ReadingUnit(title,part,clipEpubSpans(spans,a,b))))
    }
    breaks.forEach { add(it.range.first); a = it.range.last+1 }
    add(text.length)
    return paragraphs
}

internal fun BookNote.verifiedHighlight(text: String): IntRange? {
    val start = highlightStart
    val end = highlightEnd
    if (start !in 0 until end || end > text.length || quote.length != end-start) return null
    return (start until end).takeIf { quote.isNotBlank() && text.regionMatches(start,quote,0,quote.length) }
}

internal fun ReadingUnit.styledEpubText(highlights: List<IntRange> = emptyList(), background: Color = Color.Transparent) = buildAnnotatedString {
    append(text)
    highlights.forEach { range ->
        if (!range.isEmpty() && range.first >= 0 && range.last < text.length)
            addStyle(SpanStyle(background=background),range.first,range.last+1)
    }
    spans.forEach { span ->
        val style = when(span.style) {
            EpubStyle.BOLD -> SpanStyle(fontWeight=FontWeight.Bold)
            EpubStyle.ITALIC -> SpanStyle(fontStyle=FontStyle.Italic)
            EpubStyle.BOLD_ITALIC -> SpanStyle(fontWeight=FontWeight.Bold,fontStyle=FontStyle.Italic)
            EpubStyle.UNDERLINE -> SpanStyle(textDecoration=TextDecoration.Underline)
            EpubStyle.MONOSPACE -> SpanStyle(fontFamily=FontFamily.Monospace)
        }
        if (span.start in 0 until span.end && span.end <= text.length) addStyle(style, span.start,span.end)
    }
}

internal fun ReadingUnit.epubJson() = JSONObject().put("title",title).put("text",text)
    .put("styles",JSONArray(spans.map { JSONObject().put("a",it.start).put("b",it.end).put("style",it.style.name) }))

internal fun readEpubUnit(o: JSONObject): ReadingUnit {
    val text = o.getString("text")
    val styles = o.optJSONArray("styles")
    val spans = (0 until (styles?.length() ?: 0).coerceAtMost(2048)).mapNotNull { i ->
        val row = styles?.optJSONObject(i) ?: return@mapNotNull null
        val a = row.optInt("a",-1)
        val b = row.optInt("b",-1)
        val style = EpubStyle.values().firstOrNull { it.name == row.optString("style") } ?: return@mapNotNull null
        if (a in 0 until b && b <= text.length) EpubTextSpan(a,b,style) else null
    }
    return ReadingUnit(o.getString("title"),text,spans)
}
