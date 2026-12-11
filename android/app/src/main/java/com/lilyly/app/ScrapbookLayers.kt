package com.lilyly.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.json.JSONObject

internal fun shiftScrapbookLayer(layers: List<PagePiece>, id: String, step: Int): List<PagePiece> {
    val index=layers.indexOfFirst {it.id==id}
    if(index<0 || step !in setOf(-1,1) || index+step !in layers.indices)return layers
    return layers.toMutableList().apply {
        val adjacent=this[index+step]
        this[index+step]=this[index]
        this[index]=adjacent
    }
}

private fun PagePiece.layerLabel(): String = when(kind) {
    "photo" -> "Photo"
    "ink" -> "Handwriting"
    "tarot" -> runCatching {JSONObject(content).optString("name","Tarot card")}.getOrDefault("Tarot card")
    "sticker" -> "Decoration"
    else -> content.replace('\n',' ').trim().take(55).ifBlank {"Text"}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScrapbookLayers(
    pieces: List<PagePiece>,
    selectedId: String?,
    select: (String) -> Unit,
    update: (PagePiece) -> Unit,
    order: (List<PagePiece>) -> Unit,
    onClose: () -> Unit
) {
    val selected=pieces.firstOrNull {it.id==selectedId}
    AlertDialog(onDismissRequest=onClose,title={Text("Scrapbook layers")},text={
        LazyColumn(Modifier.testTag("scrapbook-layers"),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            item {
                Text("Choose a layer without touching the canvas. The top of this list is the front of the page.")
                if(pieces.isEmpty())Text("There are no layers on this page yet.")
                if(selected!=null) {
                    val index=pieces.indexOfFirst {it.id==selected.id}
                    val maxX=(1f-selected.width).coerceAtLeast(0f)
                    fun move(dx:Float,dy:Float) = update(selected.copy(x=(selected.x+dx).coerceIn(0f,maxX),y=(selected.y+dy).coerceIn(0f,.85f)))
                    Text("Selected · ${selected.layerLabel()}",style=MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        TextButton(enabled=index<pieces.lastIndex,onClick={order(shiftScrapbookLayer(pieces,selected.id,1))}) {Text("One layer forward")}
                        TextButton(enabled=index>0,onClick={order(shiftScrapbookLayer(pieces,selected.id,-1))}) {Text("One layer back")}
                    }
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        TextButton(enabled=selected.x>0f,onClick={move(-.04f,0f)}) {Text("Move left")}
                        TextButton(enabled=selected.x<maxX,onClick={move(.04f,0f)}) {Text("Move right")}
                        TextButton(enabled=selected.y>0f,onClick={move(0f,-.04f)}) {Text("Move up")}
                        TextButton(enabled=selected.y<.85f,onClick={move(0f,.04f)}) {Text("Move down")}
                        TextButton(onClick={update(selected.copy(x=maxX/2f))}) {Text("Centre horizontally")}
                    }
                }
                HorizontalDivider()
            }
            items(pieces.asReversed(),key={it.id}) {piece ->
                FilterChip(piece.id==selectedId,{select(piece.id)},label={Text(piece.layerLabel())},modifier=Modifier.testTag("layer-${piece.id}"))
            }
        }
    },confirmButton={TextButton(onClick=onClose){Text("Back to canvas")}})
}
