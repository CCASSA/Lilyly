package com.lilyly.app

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun VisualScrapbookExport(entries: List<JournalEntry>) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var choosing by rememberSaveable {mutableStateOf(false)}
    var selection by rememberSaveable {mutableStateOf(arrayListOf<String>())}
    var chosen by remember {mutableStateOf<List<JournalEntry>>(emptyList())}
    var preparing by remember {mutableStateOf(false)}
    var pageIndex by remember {mutableIntStateOf(0)}
    var tempDirectory by remember {mutableStateOf<File?>(null)}
    var pendingName by rememberSaveable {mutableStateOf<String?>(null)}
    var status by rememberSaveable {mutableStateOf("")}
    val currentSelection=entries.filter {it.id in selection}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) {uri ->
        val name=pendingName
        val file=name?.takeIf {it.matches(Regex("visual-scrapbook-[0-9]+\\.pdf"))}?.let {File(context.cacheDir,it)}
        pendingName=null
        if(uri==null)file?.delete()
        else scope.launch(Dispatchers.Main.immediate) {
            preparing=true
            try {
                withContext(Dispatchers.IO) {
                    val prepared=checkNotNull(file?.takeIf {it.isFile}) {"The prepared booklet expired. Prepare it again."}
                    context.contentResolver.openOutputStream(uri,"wt")?.use {output->prepared.inputStream().use {it.copyTo(output)}} ?: error("The destination could not be opened.")
                }
                status="Visual scrapbook PDF saved."
            } catch(cancelled: CancellationException) {throw cancelled}
            catch(error: Exception) {status=error.message ?: "The PDF could not be saved."}
            finally {file?.delete();preparing=false}
        }
    }
    fun abandon(message: String) {
        val stage=tempDirectory
        tempDirectory=null;chosen=emptyList();preparing=false;status=message
        if(stage!=null)scope.launch(Dispatchers.IO) {stage.deleteRecursively()}
    }
    fun finish(stage: File, count: Int) {
        chosen=emptyList()
        scope.launch(Dispatchers.Main.immediate) {
            try {
                val pdf=withContext(Dispatchers.IO) {
                    File.createTempFile("visual-scrapbook-",".pdf",context.cacheDir).also {target ->
                        writeVisualScrapbookPdf(List(count){File(stage,"$it.png")},target)
                    }
                }
                pendingName=pdf.name
                picker.launch("Lilyly-visual-scrapbook.pdf")
            } catch(cancelled: CancellationException) {throw cancelled}
            catch(error: Exception) {
                pendingName?.let {File(context.cacheDir,it).delete()}
                pendingName=null
                status=error.message ?: "The scrapbook could not be prepared."
            } finally {
                withContext(kotlinx.coroutines.NonCancellable+Dispatchers.IO) {stage.deleteRecursively()}
                tempDirectory=null;preparing=false
            }
        }
    }
    TextButton(enabled=entries.isNotEmpty() && !preparing && pendingName==null,onClick={
        choosing=true;selection=arrayListOf();status=""
    }) {Text("Export visual scrapbook")}
    if(preparing && chosen.isEmpty())Text("Preparing your visual PDF…",style=MaterialTheme.typography.bodySmall)
    if(status.isNotBlank())Text(status,modifier=Modifier.testTag("visual-scrapbook-status"),style=MaterialTheme.typography.bodySmall)
    if(choosing)AlertDialog(onDismissRequest={choosing=false},title={Text("Choose scrapbook pages")},text={
        LazyColumn(Modifier.testTag("visual-scrapbook-selection"),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            item {
                Text("Choose up to $maxVisualScrapbookPages saved pages in the order shown. The PDF keeps the canvas layout and excludes anything outside it.")
                Text("The PDF is not encrypted. Choose a private destination.",style=MaterialTheme.typography.bodySmall)
                Text("${currentSelection.size} selected",style=MaterialTheme.typography.labelLarge)
            }
            items(entries,key={it.id}) {page ->
                val included=page.id in selection
                FilterChip(included,{selection=ArrayList(if(included) selection-page.id else selection+page.id)},
                    enabled=included || currentSelection.size<maxVisualScrapbookPages,
                    label={Text(page.title.ifBlank {"Untitled page"})},modifier=Modifier.testTag("visual-page-${page.id}"))
            }
        }
    },confirmButton={TextButton(enabled=currentSelection.isNotEmpty(),onClick={
        val directory=File(context.cacheDir,"scrapbook-stage-${java.util.UUID.randomUUID()}")
        choosing=false
        if(directory.mkdir()) {
            tempDirectory=directory;pageIndex=0;chosen=currentSelection.toList();preparing=true
        } else status="There was not enough space to prepare the export."
    }) {Text("Prepare visual PDF")}},dismissButton={TextButton(onClick={choosing=false}){Text("Keep private")}})
    val stage=tempDirectory
    if(stage!=null && pageIndex in chosen.indices) {
        val entry=chosen[pageIndex]
        Dialog(onDismissRequest={abandon("Export cancelled.")},properties=DialogProperties(usePlatformDefaultWidth=false)) {
            Surface {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Preparing scrapbook · ${pageIndex+1} of ${chosen.size}",style=MaterialTheme.typography.titleLarge)
                    TextButton(onClick={abandon("Export cancelled.")}) {Text("Cancel export")}
                    Column(Modifier.heightIn(max=540.dp).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally) {
                        key(entry.id) {RenderVisualScrapbookPage(entry,File(stage,"$pageIndex.png"),onReady={
                            if(pageIndex==chosen.lastIndex) finish(stage,chosen.size) else pageIndex++
                        },onError={abandon(it)})}
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderVisualScrapbookPage(page: JournalEntry,target: File,onReady: ()->Unit,onError: (String)->Unit) {
    val view=LocalView.current
    val layer=rememberGraphicsLayer()
    val pieces=remember(page.canvasJson) {pagePieces(page.canvasJson)}
    val photos=remember {mutableStateMapOf<String,Boolean>()}
    val expected=buildList {
        if(page.imageUri.isNotBlank())add("legacy-${page.imageUri}")
        addAll(pieces.filter {it.kind=="photo"}.map {"piece-${it.id}-${it.content}"})
    }
    val ready=expected.all {photos[it]==true}
    val unavailable=expected.any {photos[it]==false}
    var artworkDrawn by remember {mutableStateOf(false)}
    val capturePosted=remember(ready) {java.util.concurrent.atomic.AtomicBoolean(false)}
    LaunchedEffect(ready,unavailable,artworkDrawn) {
        if(unavailable){
            withContext(Dispatchers.Main.immediate) {
                onError("A photo on ${page.title.ifBlank {"this page"}} could not be opened. No PDF was saved.")
            }
            return@LaunchedEffect
        }
        if(!ready || !artworkDrawn) {
            kotlinx.coroutines.delay(15_000)
            withContext(Dispatchers.Main.immediate) {
                onError(if(!ready) "A photo took too long to load. No PDF was saved." else "The canvas could not be captured. No PDF was saved.")
            }
            return@LaunchedEffect
        }
        try {
            withContext(Dispatchers.Main.immediate) {
                val size=layer.size
                require(size.width>0 && size.height>0 && size.width.toLong()*size.height<=6_000_000L) {"The canvas could not be captured."}
                val raw=layer.toImageBitmap().asAndroidBitmap()
                withContext(Dispatchers.IO) {
                    val scale=min(1f,min(1000f/raw.width,1200f/raw.height))
                    val bitmap=if(scale<1f)Bitmap.createScaledBitmap(raw,(raw.width*scale).roundToInt(),(raw.height*scale).roundToInt(),true) else raw
                    try {
                        check(target.outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}) {"The page could not be prepared."}
                    } finally {if(bitmap!==raw)bitmap.recycle()}
                }
                onReady()
            }
        } catch(cancelled: CancellationException) {throw cancelled}
        catch(error: Exception) {withContext(Dispatchers.Main.immediate) {onError(error.message ?: "The page could not be prepared.")}}
    }
    Box(Modifier.widthIn(max=400.dp)) {
        ScrapbookArtwork(page,pieces,Modifier.drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
            // Signal completion after the render pass on Android's UI thread.
            if(ready && capturePosted.compareAndSet(false,true)) view.post {artworkDrawn=true}
        },onPhotoState={id,loaded -> if(loaded==null)photos.remove(id) else photos[id]=loaded})
    }
}
