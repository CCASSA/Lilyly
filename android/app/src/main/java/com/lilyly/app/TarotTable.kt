package com.lilyly.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONArray

@Composable
internal fun TarotTable(
    layout: List<TarotPosition>,
    labels: List<String>,
    faces: List<String?> = emptyList(),
    faceDescriptions: List<String?> = faces,
    selected: Int? = null,
    onChoose: ((Int) -> Unit)? = null,
    onPlace: ((TarotPosition) -> Unit)? = null
) {
    val tileWidth=48.dp
    val tileHeight=64.dp
    val move by rememberUpdatedState(onPlace)
    val setup=if(onPlace!=null) Modifier.pointerInput(Unit) {
        detectTapGestures { tap ->
            val xSpace=(size.width-tileWidth.toPx()).coerceAtLeast(1f)
            val ySpace=(size.height-tileHeight.toPx()).coerceAtLeast(1f)
            move?.invoke(TarotPosition(((tap.x-tileWidth.toPx()/2)/xSpace).coerceIn(0f,1f),
                ((tap.y-tileHeight.toPx()/2)/ySpace).coerceIn(0f,1f)))
        }
    } else Modifier
    val shape=MaterialTheme.shapes.medium
    BoxWithConstraints(Modifier.fillMaxWidth().height(245.dp).testTag("tarot-table").clip(shape)
        .background(MaterialTheme.colorScheme.surfaceVariant).border(1.dp,MaterialTheme.colorScheme.outline,shape).then(setup)) {
        val freeWidth=(maxWidth-tileWidth).coerceAtLeast(0.dp)
        val freeHeight=(maxHeight-tileHeight).coerceAtLeast(0.dp)
        val order=layout.indices.filter {it!=selected} + listOfNotNull(selected?.takeIf {it in layout.indices})
        order.forEach { index ->
            key(index) {
                val point=layout[index]
                val current=index==selected
                val label="${index+1}. ${labels[index]}"
                val description=faceDescriptions.getOrNull(index)?.let {"$label, $it"} ?: label
                Box(Modifier.offset(freeWidth*point.x,freeHeight*point.y).size(tileWidth,tileHeight)
                    .clip(MaterialTheme.shapes.small)
                    .background(if(current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                    .border(1.dp,MaterialTheme.colorScheme.primary,MaterialTheme.shapes.small)
                    .then(if(onChoose!=null) Modifier.clickable {onChoose(index)} else Modifier)
                    .semantics(mergeDescendants=true) {contentDescription=description}
                    .testTag("tarot-table-card-$index"),contentAlignment=Alignment.Center) {
                    Text("${index+1}"+(faces.getOrNull(index)?.let {"\n$it"} ?: ""),textAlign=TextAlign.Center,
                        style=MaterialTheme.typography.labelMedium,maxLines=2)
                }
            }
        }
    }
}

@Composable
internal fun TarotTableEditor(labels: List<String>, initial: List<TarotPosition>, onSave: (List<TarotPosition>) -> Unit, onCancel: () -> Unit) {
    var selected by rememberSaveable {mutableIntStateOf(0)}
    var draft by rememberSaveable {
        mutableStateOf(tarotLayoutJson(initial.ifEmpty {defaultTarotLayout(labels.size)}).toString())
    }
    val layout=remember(draft) {readTarotLayout(JSONArray(draft),labels.size)}
    fun place(point:TarotPosition) {
        draft=tarotLayoutJson(layout.toMutableList().apply {this[selected]=point}).toString()
    }
    fun move(dx:Float,dy:Float) {
        val point=layout[selected]
        place(TarotPosition((point.x+dx).coerceIn(0f,1f),(point.y+dy).coerceIn(0f,1f)))
    }
    AlertDialog(onDismissRequest=onCancel,title={Text("Lay out your spread")},text={
        Column(Modifier.verticalScroll(rememberScrollState()).testTag("tarot-table-editor"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Pick a card, then tap an open spot on the table or move it with the arrows.")
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                items(labels.indices.toList()) {i ->
                    FilterChip(selected==i,{selected=i},label={Text((i+1).toString())},
                        modifier=Modifier.semantics {contentDescription="Select position ${i+1}: ${labels[i]}"})
                }
            }
            Text("${selected+1}. ${labels[selected]}",style=MaterialTheme.typography.titleSmall)
            TarotTable(layout,labels,selected=selected,onChoose={selected=it},onPlace=::place)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
                IconButton(onClick={move(-.1f,0f)}) {Icon(Icons.Default.ArrowBack,"Move left")}
                IconButton(onClick={move(0f,-.1f)}) {Icon(Icons.Default.ArrowUpward,"Move up")}
                IconButton(onClick={move(0f,.1f)}) {Icon(Icons.Default.ArrowDownward,"Move down")}
                IconButton(onClick={move(.1f,0f)}) {Icon(Icons.Default.ArrowForward,"Move right")}
            }
        }
    },confirmButton={TextButton(onClick={onSave(layout)}) {Text("Use this layout")}},
        dismissButton={TextButton(onClick=onCancel) {Text("Cancel")}})
}
