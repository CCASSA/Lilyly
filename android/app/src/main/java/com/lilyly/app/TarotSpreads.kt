package com.lilyly.app

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TarotPosition(val x: Float, val y: Float) {
    fun toJson() = JSONObject().put("x", x.toDouble()).put("y", y.toDouble())
    fun isOnTable() = x in 0f..1f && y in 0f..1f
}

internal fun readTarotPosition(o: JSONObject?): TarotPosition? = o?.let {
    TarotPosition(it.optDouble("x").toFloat(),it.optDouble("y").toFloat()).takeIf(TarotPosition::isOnTable)
}

internal fun tarotLayoutJson(positions: List<TarotPosition>) = JSONArray(positions.map {it.toJson()})
internal fun readTarotLayout(raw: JSONArray?, count: Int): List<TarotPosition> {
    if (raw == null || raw.length() != count || count !in 1..maxPersonalTarotPositions) return emptyList()
    return (0 until count).map { readTarotPosition(raw.optJSONObject(it)) ?: return emptyList() }
}

internal fun defaultTarotLayout(count: Int): List<TarotPosition> {
    val cols=if(count>6) 4 else minOf(count,3)
    val rows=(count+cols-1)/cols
    return List(count) { TarotPosition(if(cols==1) .5f else (it%cols).toFloat()/(cols-1),
        if(rows==1) .5f else (it/cols).toFloat()/(rows-1)) }
}

data class TarotSpread(val id:String=UUID.randomUUID().toString(),val name:String="",val positions:List<String> = listOf(""),
    val layout:List<TarotPosition> = emptyList()) {
    fun toJson()=JSONObject().put("id",id).put("name",name).put("positions",JSONArray(positions))
        .apply { if(layout.isNotEmpty()) put("layout",tarotLayoutJson(layout)) }

    companion object {
        fun fromJson(o: JSONObject, id: String = o.getString("id")): TarotSpread {
            val a=o.getJSONArray("positions")
            val labels=(0 until a.length()).map {a.getString(it)}
            return TarotSpread(id,o.getString("name"),labels,readTarotLayout(o.optJSONArray("layout"),labels.size))
        }
    }
}
internal const val maxPersonalTarotPositions = 12

val builtInTarotSpreads=listOf(
    TarotSpread("quiet","One quiet question",listOf("A reflection")),
    TarotSpread("lanterns","Three lanterns",listOf("What is here","What needs care","A next step")),
    TarotSpread("bloom","Root & bloom",listOf("The root","What is growing","What to release"))
)
fun tarotSpreadError(spread:TarotSpread):String? = when {
    spread.id.isBlank() || spread.id in builtInTarotSpreads.map {it.id} -> "Choose a personal spread to edit."
    spread.name.isBlank() || spread.name.length>80 -> "Give your spread a name of 1–80 characters."
    spread.positions.size !in 1..maxPersonalTarotPositions -> "Use one to twelve card positions."
    spread.positions.any {it.isBlank() || it.length>120} -> "Each position needs a question or label of 1–120 characters."
    spread.layout.isNotEmpty() && (spread.layout.size != spread.positions.size || spread.layout.any {!it.isOnTable()}) -> "Every card needs a place on the table."
    else -> null
}
fun readTarotSpreads(settings:JSONObject):List<TarotSpread> {
    val saved=settings.optJSONObject("tarotSpreads") ?: return emptyList()
    return saved.keys().asSequence().mapNotNull {id ->runCatching {
        val spread=TarotSpread.fromJson(saved.getJSONObject(id),id)
        spread.takeIf {tarotSpreadError(it)==null}
    }.getOrNull()}.toList().sortedWith(compareBy<TarotSpread> {it.name.lowercase()}.thenBy {it.id})
}
fun tarotSpreadsJson(spreads:List<TarotSpread>)=JSONObject().apply {spreads.forEach {put(it.id,it.toJson())}}

/** Position every card in bounds, preserving draw order. Existing journal pages are not rerendered. */
internal fun tarotJournalPieces(cards: List<DrawnCard>): List<PagePiece> {
    val columns = if (cards.size > 6) 4 else 3
    val width = if (columns == 4) .21f else .27f
    val step = if (columns == 4) .24f else .31f
    return cards.mapIndexed { index, card ->
        card.layoutPosition?.let { point ->
            return@mapIndexed PagePiece(kind="tarot",content=card.toJson().toString(),
                x=.04f+point.x*.76f,y=.28f+point.y*.54f,width=.16f)
        }
        PagePiece(kind="tarot",content=card.toJson().toString(),x=.04f+(index%columns)*step,
            y=.28f+(index/columns)*.21f,width=width)
    }
}
