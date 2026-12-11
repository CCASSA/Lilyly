package com.lilyly.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarotSpreadsScreen(store:AppStore,onBack:()->Unit,onUse:(String)->Unit) {
    var draft by rememberSaveable {mutableStateOf<String?>(null)}
    var removing by rememberSaveable {mutableStateOf<String?>(null)}
    BackHandler(onBack=onBack)
    Scaffold(topBar={TopAppBar(title={Text("Spreads of your own")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.ArrowBack,"Back to tarot")}})}) {padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("personal-spreads"),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            item {
                Text("Let your questions shape the cards",style=MaterialTheme.typography.headlineMedium)
                Text("Create one to twelve positions, each with a question or intention. The cards offer a reflective perspective.")
                Button(onClick={draft=TarotSpread().toJson().toString()}) {Text("Create a spread")}
            }
            if(store.tarotSpreads.isEmpty())item {BotanicalDivider();Text("A spread shaped by you",style=MaterialTheme.typography.titleLarge);Text("Try a question for where you are, what needs care, and what you want to carry forward.")}
            items(store.tarotSpreads.sortedBy {it.name.lowercase()},key={it.id}) {spread ->
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    BotanicalDivider()
                    Text(spread.name,style=MaterialTheme.typography.headlineSmall)
                    spread.positions.forEachIndexed {i,label ->Text("${i+1} · $label")}
                    if(spread.layout.isNotEmpty()) Text("Custom table layout",style=MaterialTheme.typography.labelMedium)
                    Button(onClick={onUse(spread.id)}) {Text("Use ${spread.name}")}
                    Row {TextButton(onClick={draft=spread.toJson().toString()}) {Text("Edit spread")};TextButton(onClick={removing=spread.id}) {Text("Remove spread")}}
                }
            }
        }
    }
    draft?.let {raw ->
        val source=TarotSpread.fromJson(JSONObject(raw))
        TarotSpreadEditor(source,onSave={store.saveTarotSpread(it);draft=null},onCancel={draft=null})
    }
    removing?.let {id ->
        AlertDialog(onDismissRequest={removing=null},title={Text("Remove this spread?")},text={Text("This removes the reusable template. Past readings and their grimoire pages keep their original cards and position labels.")},
            confirmButton={TextButton(onClick={store.deleteTarotSpread(id);removing=null}) {Text("Remove template")}},
            dismissButton={TextButton(onClick={removing=null}) {Text("Keep spread")}})
    }
}

@Composable
private fun TarotSpreadEditor(source:TarotSpread,onSave:(TarotSpread)->Unit,onCancel:()->Unit) {
    var name by rememberSaveable(source.id) {mutableStateOf(source.name)}
    var positions by rememberSaveable(source.id) {mutableStateOf(source.positions.joinToString("\n"))}
    val originalLayout=tarotLayoutJson(source.layout).toString()
    var layoutJson by rememberSaveable(source.id) {mutableStateOf(originalLayout)}
    var layingOut by rememberSaveable(source.id) {mutableStateOf(false)}
    var discard by rememberSaveable(source.id) {mutableStateOf(false)}
    val changed=name!=source.name || positions!=source.positions.joinToString("\n") || layoutJson!=originalLayout
    val close={if(changed)discard=true else onCancel()}
    val labels=positions.lines().map {it.trim()}
    val layout=readTarotLayout(JSONArray(layoutJson),labels.size)
    val value=source.copy(name=name.trim(),positions=labels,layout=layout)
    val error=tarotSpreadError(value)
    val keyboard=LocalSoftwareKeyboardController.current
    val focus=LocalFocusManager.current
    if(layingOut) {
        TarotTableEditor(labels,layout,onSave={layoutJson=tarotLayoutJson(it).toString();layingOut=false},onCancel={layingOut=false})
    } else AlertDialog(onDismissRequest=close,title={Text("Shape your spread")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name,{name=it},label={Text("Spread name")},singleLine=true,modifier=Modifier.fillMaxWidth())
            Text("One question or label per line, in card order. Use up to twelve lines. Move a line to change the card order.")
            OutlinedTextField(positions,{positions=it},label={Text("Card positions")},minLines=3,maxLines=6,modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={keyboard?.hide();focus.clearFocus()}))
            TextButton(enabled=labels.size in 1..maxPersonalTarotPositions && labels.all {it.isNotBlank() && it.length<=120},
                onClick={keyboard?.hide();focus.clearFocus();layingOut=true}) {Text("Arrange cards on a table")}
            if(layout.isNotEmpty()) TextButton(onClick={layoutJson="[]"}) {Text("Use the standard grid")}
            else if(layoutJson!="[]") Text("The number of cards changed. Arrange them again to keep a table layout.",
                style=MaterialTheme.typography.bodySmall)
            if(error!=null)Text(error,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
            Text("Changes apply to future draws. Saved readings keep their original layout and wording.",style=MaterialTheme.typography.bodySmall)
        }
    },confirmButton={TextButton(enabled=error==null,onClick={keyboard?.hide();focus.clearFocus();onSave(value)}) {Text("Keep spread")}},dismissButton={TextButton(onClick=close) {Text("Cancel")}})
    if(discard)AlertDialog(onDismissRequest={discard=false},title={Text("Leave these changes?")},text={Text("Your unsaved spread changes will be discarded.")},confirmButton={TextButton(onClick=onCancel){Text("Discard changes")}},dismissButton={TextButton(onClick={discard=false}){Text("Keep editing")}})
}
