package com.lilyly.app

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Normalized positions keep a page portable between different phone widths. */
data class PagePiece(val id: String = UUID.randomUUID().toString(), val kind: String = "text", val content: String = "", val x: Float = .12f, val y: Float = .25f, val width: Float = .55f, val rotation: Float = 0f, val sourceUrl:String="", val sourceCredit:String="") {
    fun json() = JSONObject().put("id", id).put("kind", kind).put("content", content).put("x", x).put("y", y).put("width", width).put("rotation", rotation).put("sourceUrl",sourceUrl).put("sourceCredit",sourceCredit)
}
fun pagePieces(json: String): List<PagePiece> = runCatching {
    val array = JSONArray(json)
    (0 until array.length()).map { i -> array.getJSONObject(i).let { o ->
        PagePiece(o.getString("id"), o.optString("kind", "text"), o.optString("content"), o.optDouble("x", .12).toFloat().coerceIn(0f, .9f), o.optDouble("y", .25).toFloat().coerceIn(0f, .9f), o.optDouble("width", .55).toFloat().coerceIn(.15f, .95f), o.optDouble("rotation", 0.0).toFloat().coerceIn(-45f, 45f), o.optString("sourceUrl"), o.optString("sourceCredit"))
    } }
}.getOrElse { emptyList() }
fun piecesJson(pieces: List<PagePiece>) = JSONArray().apply { pieces.forEach { put(it.json()) } }.toString()

@Composable
internal fun ScrapbookCanvas(entry: JournalEntry, onChange: (JournalEntry) -> Unit, onPhoto: () -> Unit, contextStamp: String) {
    val context=androidx.compose.ui.platform.LocalContext.current
    var sourceError by remember {mutableStateOf("")}
    var layersOpen by rememberSaveable(entry.id) {mutableStateOf(false)}
    val pieces = remember(entry.canvasJson) { pagePieces(entry.canvasJson) }
    var selectedId by rememberSaveable(entry.id) { mutableStateOf<String?>(null) }
    val selected = pieces.firstOrNull { it.id == selectedId }
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var exportReview by remember(entry.id) { mutableStateOf(false) }
    var captureCanvas by remember(entry.id) { mutableStateOf(false) }
    var savingImage by remember(entry.id) { mutableStateOf(false) }
    var pendingImage by remember(entry.id) { mutableStateOf<Bitmap?>(null) }
    var exportStatus by remember(entry.id) { mutableStateOf("") }
    val loadedImages = remember(entry.id) { mutableStateMapOf<String, Boolean>() }
    val localPhotoKeys = buildList {
        if (entry.imageUri.isNotBlank()) add("legacy-${entry.imageUri}")
        addAll(pieces.filter { it.kind == "photo" }.map { "piece-${it.id}-${it.content}" })
    }
    val imagesReady = localPhotoKeys.all { loadedImages[it] == true }
    val missingMedia = localPhotoKeys.any { loadedImages[it] == false }
    val destination = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val snapshot = pendingImage
        pendingImage = null
        if (uri == null) return@rememberLauncherForActivityResult
        if (snapshot == null) {
            exportStatus = "The image preview expired. Open Export canvas image and try again."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            savingImage = true
            try {
                withContext(Dispatchers.IO) {
                    val written = context.contentResolver.openOutputStream(uri, "wt")
                        ?.use { output -> snapshot.compress(Bitmap.CompressFormat.PNG, 100, output) }
                    check(written == true) { "The selected destination could not be written." }
                }
                exportStatus = "Canvas image saved."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                exportStatus = "Could not save the canvas image. Choose another destination and try again."
            } finally {
                savingImage = false
            }
        }
    }

    val latestEntry by rememberUpdatedState(entry)
    var undo by remember(entry.id) { mutableStateOf<List<String>>(emptyList()) }
    var redo by remember(entry.id) { mutableStateOf<List<String>>(emptyList()) }
    fun changeCanvas(json:String) {
        if(json==latestEntry.canvasJson)return
        undo=(undo+latestEntry.canvasJson).takeLast(60);redo=emptyList()
        onChange(latestEntry.copy(canvasJson=json))
    }
    fun update(piece: PagePiece) { changeCanvas(piecesJson(pagePieces(latestEntry.canvasJson).map { if (it.id == piece.id) piece else it })) }
    fun add(kind: String, content: String) {
        val piece = PagePiece(kind = kind, content = content, y = (.22f + pieces.size * .06f).coerceAtMost(.7f))
        changeCanvas(piecesJson(pieces + piece)); selectedId = piece.id
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("Parchment", "Lined", "Midnight", "Botanical")) { paper -> FilterChip(entry.paper == paper, { onChange(entry.copy(paper = paper)) }, label = { Text(paper) }) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { FilledTonalButton(onClick = { add("text", "A thought to keep…") }) { Text("+ Words") } }
            item { FilledTonalButton(onClick = onPhoto) { Text("+ Photo") } }
            item { FilledTonalButton(onClick = { add("sticker", "❦") }) { Text("+ Botanical") } }
            item { FilledTonalButton(onClick = { add("sticker", "☾ ✧") }) { Text("+ Celestial") } }
            item { FilledTonalButton(onClick = { add("text", contextStamp) }) { Text("+ Today's context") } }
        }
        Row {
            TextButton(enabled=undo.isNotEmpty(),onClick={redo=redo+entry.canvasJson;onChange(entry.copy(canvasJson=undo.last()));undo=undo.dropLast(1);selectedId=null}) {Text("Undo")}
            TextButton(enabled=redo.isNotEmpty(),onClick={undo=undo+entry.canvasJson;onChange(entry.copy(canvasJson=redo.last()));redo=redo.dropLast(1);selectedId=null}) {Text("Redo")}
        }
        TextButton(onClick={layersOpen=true}) {Text("Manage layers")}
        Text("Drag an element to move it, or use Manage layers. Select it to edit, resize or turn it.", style = MaterialTheme.typography.bodySmall)
        val captureModifier = if (captureCanvas) Modifier.drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        } else Modifier
        ScrapbookArtwork(entry,pieces,captureModifier,selectedId,onSelect={selectedId=it},onMove={update(it)},
            onPhotoState={key,ready -> if(ready==null)loadedImages.remove(key) else loadedImages[key]=ready})
        TextButton(enabled = imagesReady && !savingImage && pendingImage == null, onClick = {
            selectedId = null
            captureCanvas = true
            exportStatus = ""
            exportReview = true
        }) { Text("Export canvas image") }
        if (!imagesReady) Text(
            if (missingMedia) "A canvas photo is unavailable. Restore or replace it before exporting."
            else "Loading canvas photos…",
            style = MaterialTheme.typography.bodySmall
        )
        if (exportStatus.isNotBlank()) Text(exportStatus, style = MaterialTheme.typography.bodySmall)
        selected?.let { piece ->
            LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                item {TextButton(onClick={val copy=piece.copy(id=UUID.randomUUID().toString(),y=(piece.y+.04f).coerceAtMost(.85f));changeCanvas(piecesJson(pieces+copy));selectedId=copy.id}) {Text("Duplicate element")}}
                item {TextButton(onClick={changeCanvas(piecesJson(pieces.filterNot {it.id==piece.id}+piece))}) {Text("Bring to front")}}
                item {TextButton(onClick={changeCanvas(piecesJson(listOf(piece)+pieces.filterNot {it.id==piece.id}))}) {Text("Send to back")}}
            }
            if (piece.kind !in listOf("photo", "tarot", "ink")) OutlinedTextField(piece.content, { update(piece.copy(content = it)) }, label = { Text("Selected ${piece.kind}") }, modifier = Modifier.fillMaxWidth())
            if(piece.sourceCredit.isNotBlank()) Text("Source · ${piece.sourceCredit}",style=MaterialTheme.typography.bodySmall)
            inspirationUrl(piece.sourceUrl)?.let {url -> TextButton(onClick={try {context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)))}catch(e:Exception){sourceError="No app is available to open this source."}}) {Text("Open source")}}
            if(sourceError.isNotBlank()) Text(sourceError)
            Text("Size")
            Slider(piece.width, { update(piece.copy(width = it,x=piece.x.coerceAtMost(1f-it))) }, valueRange = .15f.. .95f)
            Text("Rotation · ${piece.rotation.roundToInt()}°")
            Slider(piece.rotation, { update(piece.copy(rotation = it)) }, valueRange = -45f..45f)
            TextButton(onClick = { changeCanvas(piecesJson(pieces.filterNot { it.id == piece.id })); selectedId = null }) { Text("Remove selected element") }
        }
    }
    if(layersOpen) ScrapbookLayers(pieces,selectedId,select={selectedId=it},update={update(it)},
        order={changeCanvas(piecesJson(it))},onClose={layersOpen=false})
    if (exportReview) AlertDialog(
        onDismissRequest = { exportReview = false; captureCanvas = false },
        title = { Text("Export this scrapbook canvas?") },
        text = { Text("Save the visible canvas, including unsaved edits, as a PNG. Editor tools and credits outside the canvas are not included. This image is not encrypted or protected by Lilyly’s app lock. Choose a private destination.") },
        confirmButton = {
            TextButton(enabled = imagesReady && !savingImage, onClick = {
                exportReview = false
                savingImage = true
                scope.launch {
                    try {
                        withFrameNanos { }
                        withFrameNanos { }
                        val size = layer.size
                        require(size.width > 0 && size.height > 0 && size.width.toLong() * size.height <= 6_000_000L)
                        pendingImage = layer.toImageBitmap().asAndroidBitmap()
                        destination.launch("Lilyly-canvas.png")
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        pendingImage = null
                        exportStatus = "Could not capture the canvas. Reopen the page and try again."
                    } finally {
                        captureCanvas = false
                        savingImage = false
                    }
                }
            }) { Text("Choose PNG destination") }
        },
        dismissButton = { TextButton(onClick = { exportReview = false; captureCanvas = false }) { Text("Keep private") } }
    )
}


@Composable
internal fun ScrapbookArtwork(
    entry: JournalEntry,
    pieces: List<PagePiece>,
    decoration: Modifier = Modifier,
    selectedId: String? = null,
    onSelect: (String) -> Unit = {},
    onMove: ((PagePiece) -> Unit)? = null,
    onPhotoState: (String, Boolean?) -> Unit
) {
    val night = entry.paper == "Midnight"
    val paperColor = if (night) Color(0xFF222032) else if (entry.paper == "Botanical") Color(0xFFE3E5D5) else Color(0xFFF0E5D1)
    val ink = if (night) Color(0xFFE8DABF) else Color(0xFF3C3035)
    BoxWithConstraints(Modifier.fillMaxWidth().height(500.dp).testTag("scrapbook-art")
        .then(decoration).clipToBounds().background(paperColor, RoundedCornerShape(6.dp))
        .border(1.dp, Gold.copy(alpha = .6f), RoundedCornerShape(6.dp))) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val pageWidth = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            // Restrained paper flecks and ruled/ornamental margins, all original vector geometry.
            for (i in 0..180) {
                val x = ((i * 73) % 997) / 997f * size.width
                val y = ((i * 139) % 991) / 991f * size.height
                drawCircle(ink.copy(alpha = .055f), 1f, Offset(x, y))
            }
            drawLine(ink.copy(alpha = .18f), Offset(18.dp.toPx(), 20.dp.toPx()), Offset(18.dp.toPx(), size.height - 20.dp.toPx()), 1f)
            if (entry.paper == "Lined") for (i in 2..17) drawLine(ink.copy(alpha = .13f), Offset(25.dp.toPx(), i * 27.dp.toPx()), Offset(size.width - 15.dp.toPx(), i * 27.dp.toPx()), 1f)
        }
        Column(Modifier.padding(30.dp)) {
            Text("❦", color = ink.copy(alpha = .65f), fontSize = 26.sp)
            Text(entry.title.ifBlank { "An unwritten page" }, color = ink, fontFamily = FontFamily.Serif, fontSize = 24.sp)
            if (entry.body.isNotBlank() && pieces.none { it.kind == "tarot" }) Text(entry.body, color = ink, fontFamily = FontFamily.Serif, fontSize = 16.sp, maxLines = 10, modifier = Modifier.padding(top = 12.dp))
            if (entry.imageUri.isNotBlank()) AsyncImage(entry.imageUri, "Existing journal photograph", Modifier.fillMaxWidth().height(160.dp).padding(top = 12.dp),
                contentScale = ContentScale.Fit, onLoading = { onPhotoState("legacy-${entry.imageUri}",null) },
                onSuccess = { onPhotoState("legacy-${entry.imageUri}",true) }, onError = { onPhotoState("legacy-${entry.imageUri}",false) })
        }
        pieces.forEach { piece -> key(piece.id) {
            val current by rememberUpdatedState(piece)
            Box(Modifier.offset { IntOffset((piece.x * widthPx).roundToInt(), (piece.y * heightPx).roundToInt()) }
                .width(pageWidth * piece.width)
                .graphicsLayer { rotationZ = piece.rotation }
                .border(if (selectedId == piece.id) 1.dp else 0.dp, if (selectedId == piece.id) Color(0xFF846047) else Color.Transparent, RoundedCornerShape(4.dp))
                .then(if (onMove == null) Modifier else Modifier.pointerInput(piece.id, widthPx, heightPx) {
                    detectDragGestures(onDragStart = { onSelect(piece.id) }, onDrag = { change, drag ->
                        change.consume()
                        onMove(current.copy(x = (current.x + drag.x / widthPx).coerceIn(0f, (1f - current.width).coerceAtLeast(0f)), y = (current.y + drag.y / heightPx).coerceIn(0f, .85f)))
                    })
                })) {
                androidx.compose.foundation.text.selection.DisableSelection {
                    TextButton(onClick = { onSelect(piece.id) }, contentPadding = PaddingValues(6.dp)) {
                        when (piece.kind) {
                            "tarot" -> {
                                val draw = runCatching { JSONObject(piece.content) }.getOrNull()
                                val card = tarotDeck.firstOrNull { it.name == draw?.optString("name") }
                                Column { Text(draw?.optString("position").orEmpty(),color=ink,style=MaterialTheme.typography.labelSmall); TarotFace(card,Modifier.fillMaxWidth(),draw?.optBoolean("reversed") ?: false) }
                            }
                            "ink" -> {
                                val inkDoc=remember(piece.content){readInk(piece.content)}
                                InkArtwork(piece.content,Modifier.fillMaxWidth().aspectRatio(if(inkDoc.width>0 && inkDoc.height>0)inkDoc.width/inkDoc.height else .8f))
                            }
                            "photo" -> AsyncImage(piece.content, "Scrapbook photograph",
                                Modifier.fillMaxWidth().height(150.dp).background(Color(0xFFF8F0E3)).padding(7.dp),
                                contentScale = ContentScale.Fit, onLoading = { onPhotoState("piece-${piece.id}-${piece.content}",null) },
                                onSuccess = { onPhotoState("piece-${piece.id}-${piece.content}",true) }, onError = { onPhotoState("piece-${piece.id}-${piece.content}",false) })
                            "sticker" -> Text(piece.content, color = ink, fontFamily = FontFamily.Serif, fontSize = (piece.width * 85).sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            else -> Text(piece.content, color = ink, fontFamily = FontFamily.Serif, fontSize = 17.sp, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        } }
    }
}
