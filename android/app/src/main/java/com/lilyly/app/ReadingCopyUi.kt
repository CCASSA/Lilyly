package com.lilyly.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ReadingCopyButton(entries:List<JournalEntry>,defaultTitle:String) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var show by rememberSaveable {mutableStateOf(false)}
    var customize by rememberSaveable {mutableStateOf(false)}
    var orderedIds by rememberSaveable {mutableStateOf(arrayListOf<String>())}
    val chosen = selectedReadingCopyEntries(entries, orderedIds)
    var title by rememberSaveable {mutableStateOf("")}
    var snapshotPath by rememberSaveable {mutableStateOf<String?>(null)}
    var busy by remember {mutableStateOf(false)}
    var message by remember {mutableStateOf("")}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")){uri->
        val snapshot=snapshotPath?.let(::File);snapshotPath=null
        if(uri==null){snapshot?.delete();busy=false}
        else scope.launch {
            busy=true
            try {
                val result=withContext(Dispatchers.IO) {
                    require(snapshot?.exists()==true){"The export selection expired. Please choose Export reading copy again."}
                    val data=org.json.JSONObject(SecurePreferences(context).openExportSelection(snapshot.readText()))
                    val temp=File.createTempFile("reading-copy-",".pdf",context.cacheDir)
                    try {
                        val result=ReadingCopyPdf(context).write(readingCopyEntries(data.getString("entries")),data.getString("title"),temp)
                        context.contentResolver.openOutputStream(uri,"wt")?.use {out->temp.inputStream().use {it.copyTo(out)}} ?: error("The selected destination could not be opened.")
                        result
                    }finally {temp.delete()}
                }
                message="Reading copy saved · ${result.pages} PDF sheets."+(if(result.missingImages>0)" ${result.missingImages} unavailable images are marked in the PDF." else "")
            }catch(e:Exception){message="Could not save the reading copy. ${e.message ?: "Please try again."}"}
            finally {snapshot?.delete();busy=false}
        }
    }
    Column {
        TextButton(enabled=entries.isNotEmpty() && !busy && snapshotPath==null,onClick={title=defaultTitle;orderedIds=ArrayList(entries.map {it.id});customize=false;show=true}) {Text("Export reading copy")}
        if(busy)Text("Preparing your reading copy…",style=MaterialTheme.typography.bodySmall)
        if(message.isNotBlank())Text(message,style=MaterialTheme.typography.bodySmall)
    }
    if(show)AlertDialog(onDismissRequest={show=false},title={Text("Keep a printable copy")},text={
        LazyColumn(Modifier.testTag("reading-copy-selection"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            item {
                Text("Export ${chosen.size} ${if(chosen.size==1)"entry" else "entries"}. ${chosen.take(3).joinToString(" → "){it.title.ifBlank {"Untitled"}}}${if(chosen.size>3)" …" else ""}")
                OutlinedTextField(title,{title=it},label={Text("Book title")},modifier=Modifier.fillMaxWidth())
                if(entries.size>1)TextButton(onClick={customize=!customize}) {Text(if(customize)"Hide page selection" else "Choose & reorder pages")}
                Text("Includes text, images, handwriting, credits and music references. This is a reading layout; scrapbook positions and rotations are not reproduced.",style=MaterialTheme.typography.bodySmall)
                Text("The PDF is not encrypted or protected by Lilyly’s app lock. Choose a private destination. Only these entries are exported; source links are not fetched.",style=MaterialTheme.typography.bodySmall)
                if(chosen.size>200)Text("Choose 200 entries or fewer.")
                if(chosen.isEmpty())Text("Choose at least one page to export.")
            }
            if(customize) {
                item {
                    Row {
                        TextButton(onClick={orderedIds=arrayListOf()}) {Text("Clear selection")}
                        TextButton(onClick={orderedIds=ArrayList(entries.map {it.id})}) {Text("Reset to all")}
                    }
                }
                val rank=chosen.mapIndexed {index,entry ->entry.id to index}.toMap()
                val display=chosen+entries.filter {it.id !in rank}
                items(display,key={it.id}) {page ->
                    val index=rank[page.id]
                    val label=page.title.ifBlank {"Untitled"}
                    Column {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Checkbox(checked=index!=null,onCheckedChange={checked ->
                                orderedIds=ArrayList(if(checked) orderedIds+page.id else orderedIds-page.id)
                            },modifier=Modifier.testTag("include-${page.id}").semantics { contentDescription="Include $label" })
                            Column {
                                Text(label)
                                Text(if(index==null)"Not included" else "Page ${index+1} in this copy",style=MaterialTheme.typography.bodySmall)
                            }
                        }
                        if(index!=null && chosen.size>1)Row {
                            val visibleIds=chosen.map {it.id}
                            TextButton(enabled=index>0,onClick={orderedIds=ArrayList(moveReadingCopyEntry(visibleIds,page.id,-1))},modifier=Modifier.testTag("earlier-${page.id}").semantics { contentDescription="Move $label earlier" }) {Text("Move earlier")}
                            TextButton(enabled=index<chosen.lastIndex,onClick={orderedIds=ArrayList(moveReadingCopyEntry(visibleIds,page.id,1))},modifier=Modifier.testTag("later-${page.id}").semantics { contentDescription="Move $label later" }) {Text("Move later")}
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    },confirmButton={TextButton(enabled=chosen.size in 1..200,onClick={
        val frozen=readingCopySnapshot(chosen);val chosenTitle=title.ifBlank {defaultTitle};show=false;busy=true
        scope.launch {
            try {
                val path=withContext(Dispatchers.IO){
                    val payload=org.json.JSONObject().put("title",chosenTitle).put("entries",frozen).toString()
                    val sealed=SecurePreferences(context).sealExportSelection(payload)
                    val file=File.createTempFile("reading-selection-",".json",context.cacheDir)
                    try {
                        file.writeText(sealed)
                        file.absolutePath
                    } catch(error: Exception) {
                        file.delete()
                        throw error
                    }
                }
                snapshotPath=path;busy=false;picker.launch(readingCopyFilename(chosenTitle))
            }catch(e:Exception){snapshotPath?.let {File(it).delete()};snapshotPath=null;busy=false;message="Could not prepare the export. Please try again."}
        }
    }){Text("Choose PDF destination")}},dismissButton={TextButton(onClick={show=false}){Text("Keep private")}})
}
