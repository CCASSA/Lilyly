package com.lilyly.app

import android.app.DatePickerDialog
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.time.LocalDate

data class PregnancyDayNote(val observations: String = "", val questions: String = "", val memories: String = "") {
    fun hasText() = listOf(observations,questions,memories).any {it.isNotBlank()}
    fun toJson() = JSONObject().put("observations",observations).put("questions",questions).put("memories",memories)
    companion object {
        fun fromJson(raw: JSONObject?) = PregnancyDayNote(raw?.optString("observations").orEmpty(),
            raw?.optString("questions").orEmpty(),raw?.optString("memories").orEmpty())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PregnancyNotebook(store: AppStore, today: LocalDate, onSymptoms: (LocalDate) -> Unit, onClose: () -> Unit) {
    val context=LocalContext.current
    var editingDay by rememberSaveable {mutableStateOf<String?>(null)}
    val dated=store.cycleLogs.filter {it.pregnancyNote.hasText()}.sortedByDescending {it.date}
    ModalBottomSheet(onDismissRequest=onClose,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxHeight(.9f).padding(horizontal=20.dp)) {
            TextButton(onClick=onClose,modifier=Modifier.align(Alignment.End)) {Text("Close notebook")}
            LazyColumn(
                Modifier.weight(1f).testTag("pregnancy-notebook"),
                contentPadding=PaddingValues(bottom=24.dp), verticalArrangement=Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Pregnancy notebook",Modifier.semantics {heading()},style=MaterialTheme.typography.headlineSmall)
                    Text("Private dated notes in your Lilyly records. Nothing is sent to a calendar or a care team.",style=MaterialTheme.typography.bodySmall)
                    if(store.cyclePreferences.mode=="Pregnancy") {
                        store.cyclePreferences.visibleDueDate()?.let {
                            Text("Due date you saved · $it",style=MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                item {
                    Column {
                        if(store.cyclePreferences.mode=="Pregnancy") {
                            TextButton(onClick={onSymptoms(today)}) {Text("Log pregnancy symptoms")}
                        }
                        TextButton(onClick={editingDay=today.toString()}) {Text("Write for today")}
                        TextButton(onClick={
                            DatePickerDialog(context,{_,year,month,day ->editingDay=LocalDate.of(year,month+1,day).toString()},
                                today.year,today.monthValue-1,today.dayOfMonth).apply {datePicker.maxDate=System.currentTimeMillis()}.show()
                        }) {Text("Choose another date")}
                    }
                }
                if(dated.isEmpty()) item {Text("A place for questions, observations, or moments you want to remember. Use only the parts you want.")}
                items(dated,key={it.id}) {log ->
                    Text(log.date,Modifier.semantics {heading()},style=MaterialTheme.typography.titleMedium)
                    val note=log.pregnancyNote
                    if(note.observations.isNotBlank())Text("Observations · ${note.observations}",maxLines=2)
                    if(note.questions.isNotBlank())Text("Questions · ${note.questions}",maxLines=2)
                    if(note.memories.isNotBlank())Text("Memories · ${note.memories}",maxLines=2)
                    TextButton(onClick={editingDay=log.date}) {Text("Edit note for ${log.date}")}
                    if(store.cyclePreferences.mode=="Pregnancy") {
                        val date=runCatching {LocalDate.parse(log.date)}.getOrNull()?.takeIf { it <= today }
                        if(date!=null) TextButton(onClick={onSymptoms(date)}) {Text("Log symptoms for $date")}
                    }
                    HorizontalDivider()
                }
            }
        }
        editingDay?.let {day ->
            val saved=store.cycleLogs.firstOrNull {it.date==day}?.pregnancyNote ?: PregnancyDayNote()
            PregnancyNoteEditor(day,saved,onCancel={editingDay=null}) {note ->
                val dayLog=store.cycleLogs.firstOrNull {it.date==day} ?: CycleLog(date=day)
                store.upsertCycle(dayLog.copy(pregnancyNote=note))
                editingDay=null
            }
        }
    }
}

@Composable
private fun PregnancyNoteEditor(day: String, saved: PregnancyDayNote, onCancel: () -> Unit, onSave: (PregnancyDayNote) -> Unit) {
    var observations by rememberSaveable(day) {mutableStateOf(saved.observations)}
    var questions by rememberSaveable(day) {mutableStateOf(saved.questions)}
    var memories by rememberSaveable(day) {mutableStateOf(saved.memories)}
    var remove by rememberSaveable(day) {mutableStateOf(false)}
    val value=PregnancyDayNote(observations.trim(),questions.trim(),memories.trim())
    AlertDialog(onDismissRequest={},title={Text("Note for $day")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(observations,{observations=it.take(4000)},label={Text("What I noticed")},minLines=2)
            OutlinedTextField(questions,{questions=it.take(4000)},label={Text("Questions I want to ask")},minLines=2)
            OutlinedTextField(memories,{memories=it.take(4000)},label={Text("What I want to remember")},minLines=2)
            if(saved.hasText())TextButton(onClick={remove=true}) {Text("Remove pregnancy note")}
        }
    },confirmButton={TextButton(enabled=value.hasText(),onClick={onSave(value)}) {Text("Save note")}},
        dismissButton={TextButton(onClick=onCancel) {Text("Cancel")}})
    if(remove) AlertDialog(onDismissRequest={remove=false},title={Text("Remove this pregnancy note?")},
        text={Text("Your other records for $day won’t change.")},
        confirmButton={TextButton(onClick={onSave(PregnancyDayNote())}) {Text("Remove note")}},
        dismissButton={TextButton(onClick={remove=false}) {Text("Keep note")}})
}
