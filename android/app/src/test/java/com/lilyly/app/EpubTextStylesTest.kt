package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class EpubTextStylesTest {
    @Test fun positionsAreClippedToAParagraphWithoutChangingTheText() {
        val text = "First\n\nSecond"
        val source = ReadingUnit("Chapter", text, listOf(EpubTextSpan(2,11,EpubStyle.BOLD)))
        assertEquals(listOf("First","Second"), source.epubParagraphs().map { it.text })
        assertEquals(EpubTextSpan(2,5,EpubStyle.BOLD), source.epubParagraphs().first().spans.single())
        assertEquals(EpubTextSpan(0,4,EpubStyle.BOLD), source.epubParagraphs().last().spans.single())
        assertEquals(source, readEpubUnit(source.epubJson()))
    }

    @Test fun legacyAndUnknownStyleFieldsDoNotPreventReading() {
        val legacy = JSONObject().put("title","Section").put("text","Readable")
        assertTrue(readEpubUnit(legacy).spans.isEmpty())
        val rows = JSONArray()
            .put(JSONObject().put("a",0).put("b",9000).put("style","BOLD"))
            .put(JSONObject().put("a",0).put("b",4).put("style","FUTURE"))
        assertEquals(ReadingUnit("Section","Readable"),readEpubUnit(legacy.put("styles",rows)))
    }
}
