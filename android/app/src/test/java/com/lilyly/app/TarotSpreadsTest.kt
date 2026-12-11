package com.lilyly.app
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import kotlin.random.Random

class TarotSpreadsTest {
    private val spread=TarotSpread("personal","My garden",listOf("Root","Rain","Light","Bloom","Release","Carry forward"))
    @Test fun spatialCoordinatesSurviveTemplateReadingAndJournalRoundTrips() {
        val layout=defaultTarotLayout(6).toMutableList().apply { this[0]=TarotPosition(.7f,.25f) }
        val custom=spread.copy(layout=layout)
        assertNull(tarotSpreadError(custom))
        assertEquals(custom,readTarotSpreads(JSONObject().put("tarotSpreads",tarotSpreadsJson(listOf(custom)))).single())
        val reading=TarotReading(drawsJson=drawTarot(custom,false,Random(4)).json())
        val saved=drawnCards(TarotReading.fromJson(reading.toJson()).drawsJson)
        assertEquals(layout,saved.map {it.layoutPosition})
        val pieces=pagePieces(piecesJson(tarotJournalPieces(saved)))
        assertEquals(.04f+.76f*.7f,pieces.first().x,.001f)
        assertEquals(.28f+.54f*.25f,pieces.first().y,.001f)
        assertTrue(pieces.all {it.x in 0f..1f && it.x+it.width<=1f && it.y in 0f..1f})
        assertNotNull(tarotSpreadError(custom.copy(layout=listOf(TarotPosition(0f,0f)))))
        val unnamed=custom.toJson().put("layout",org.json.JSONArray().put(JSONObject().put("x",-2).put("y",0)))
        assertTrue(TarotSpread.fromJson(unnamed).layout.isEmpty())
    }
    @Test fun customSpreadsRoundTripWhileOlderSettingsRemainEmpty() {
        assertTrue(readTarotSpreads(JSONObject()).isEmpty())
        assertEquals(listOf(spread),readTarotSpreads(JSONObject().put("tarotSpreads",tarotSpreadsJson(listOf(spread)))))
    }
    @Test fun invalidRowsCannotOverrideBuiltinsOrBreakOtherTemplates() {
        val rows=tarotSpreadsJson(listOf(spread)).put("broken","not an object").put("quiet",spread.copy(id="quiet").toJson())
        assertEquals(listOf(spread),readTarotSpreads(JSONObject().put("tarotSpreads",rows)))
        assertNotNull(tarotSpreadError(spread.copy(positions=emptyList())))
        assertNotNull(tarotSpreadError(spread.copy(positions=List(13){"Position"})))
        assertNotNull(tarotSpreadError(spread.copy(positions=listOf(" "))))
        assertNotNull(tarotSpreadError(spread.copy(name="")))
        assertNotNull(tarotSpreadError(spread.copy(name="x".repeat(81))))
        assertNotNull(tarotSpreadError(spread.copy(positions=listOf("x".repeat(121)))))
    }
    @Test fun sixCardsKeepPositionOrderWithoutRepeatingCards() {
        val cards=drawTarot(spread.positions,false,Random(27))
        assertEquals(spread.positions,cards.map {it.position})
        assertEquals(6,cards.map {it.name}.toSet().size)
        assertTrue(cards.none {it.reversed})
    }
    @Test fun backupMergeKeepsCurrentSpreadAndAddsOtherTemplates() {
        fun settings(rows:List<TarotSpread>)=mapOf("settings" to JSONObject().put("tarotSpreads",tarotSpreadsJson(rows)).toString())
        val other=spread.copy(id="other",name="Another")
        val merged=mergeSnapshots(settings(listOf(spread)),settings(listOf(spread.copy(name="Older name"),other)))
        val restored=readTarotSpreads(JSONObject(merged.getValue("settings")))
        assertEquals(setOf(spread,other),restored.toSet())
    }
    @Test fun readingsKeepTheirOwnLabelsAfterTemplateChanges() {
        val reading=TarotReading(spread=spread.name,drawsJson=drawTarot(spread.positions,true,Random(1)).json())
        val revised=spread.copy(name="New garden",positions=listOf("A different question"))
        assertNotEquals(revised.name,reading.spread)
        assertEquals(spread.positions,drawnCards(TarotReading.fromJson(reading.toJson()).drawsJson).map {it.position})
    }
    @Test fun twelvePositionTemplateAndJournalCopyKeepOrderInBounds() {
        val expanded=spread.copy(positions=List(12) {"Position ${it+1}"})
        assertNull(tarotSpreadError(expanded))
        assertEquals(expanded,readTarotSpreads(JSONObject().put("tarotSpreads",tarotSpreadsJson(listOf(expanded)))).single())
        val draws=drawTarot(expanded.positions,false,Random(20))
        assertEquals(12,draws.map {it.name}.toSet().size)
        val pieces=pagePieces(piecesJson(tarotJournalPieces(draws)))
        assertEquals(expanded.positions,pieces.map { JSONObject(it.content).getString("position") })
        assertEquals(12,pieces.map {it.x to it.y}.toSet().size)
        assertTrue(pieces.all {it.x+it.width<=1f && it.y in 0f..0.9f})
    }
}
