package com.lilyly.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate

internal data class RecordedObservation(val date: LocalDate, val intensity: ObservationIntensity?)

internal fun cycleObservationHistory(logs: List<CycleLog>, today: LocalDate, days: Int?): Map<String, List<RecordedObservation>> {
    val first = days?.takeIf { it > 0 }?.let { today.minusDays(it.toLong() - 1) }
    val dates = logs.mapNotNull { log ->
        val date = runCatching { LocalDate.parse(log.date) }.getOrNull() ?: return@mapNotNull null
        if (date > today || (first != null && date < first)) null else date to log
    }.distinctBy { it.first }.sortedByDescending { it.first }
    val index = mutableMapOf<String, MutableList<RecordedObservation>>()
    dates.forEach { (date, log) ->
        log.selections.forEach { label ->
            index.getOrPut(label) { mutableListOf() }.add(RecordedObservation(date,log.observationIntensity[label]))
        }
    }
    return index
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CycleObservationHistorySheet(logs: List<CycleLog>, today: LocalDate, onEdit: (LocalDate) -> Unit, onClose: () -> Unit) {
    val language = observationLanguage()
    val focusManager = LocalFocusManager.current
    var days by rememberSaveable { mutableStateOf<Int?>(90) }
    var query by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val entries = remember(logs,today,days) { cycleObservationHistory(logs,today,days) }
    val visibleCounts = remember(entries,language) { entries.keys.map(language::label).groupingBy { it }.eachCount() }
    fun name(canonical: String): String {
        val label = language.label(canonical)
        return if (label != canonical && (visibleCounts[label] ?: 0) > 1) "$label ($canonical)" else label
    }
    val matching = entries.keys.filter { language.matches(it, query.trim()) }.sortedBy(::name)
    val symptom = chosen
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxHeight(.92f).padding(horizontal = 20.dp)) {
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("Close symptom history") }
            key(symptom) {
                LazyColumn(
                    Modifier.weight(1f).testTag("cycle-observation-history"),
                    verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item("history-title") {
                        Text("Symptom history", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                        Text("Only dates you recorded. A missing date doesn’t mean a symptom was absent.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (symptom == null) {
                        item("history-filters") {
                            OutlinedTextField(query,{ query = it.take(100) },label={Text("Find a recorded symptom")},
                                singleLine=true,modifier=Modifier.fillMaxWidth(),
                                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                                keyboardActions=KeyboardActions(onSearch={ focusManager.clearFocus() }))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(30 to "30 days", 90 to "90 days", null to "All dates").forEach { (value, title) ->
                                    FilterChip(days == value, { days = value }, label = { Text(title) })
                                }
                            }
                        }
                        if (matching.isEmpty()) item {
                            Text(if (entries.isEmpty()) "No observations logged in this date range." else "No recorded symptoms match this search.")
                        }
                        items(matching, key = { "history-symptom:$it" }) { canonical ->
                            val count = entries.getValue(canonical).size
                            TextButton(onClick = { focusManager.clearFocus(); chosen = canonical }) {
                                Text("${name(canonical)} · $count ${if (count == 1) "recorded day" else "recorded days"}")
                            }
                        }
                    } else {
                        item("history-detail") {
                            TextButton(onClick = { chosen = null }) { Text("Back to symptoms") }
                            Text(name(symptom), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                            Text(days?.let { "Last $it days" } ?: "All dates", style = MaterialTheme.typography.bodySmall)
                            CycleObservationCopyButton(name(symptom), entries[symptom].orEmpty(), today, days)
                        }
                        items(entries[symptom].orEmpty(), key = { "history-date:${it.date}" }) { visit ->
                            TextButton(onClick = { onEdit(visit.date) }) {
                                Column {
                                    Text("Open log for ${visit.date}")
                                    Text(visit.intensity?.label ?: "Intensity not rated", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
