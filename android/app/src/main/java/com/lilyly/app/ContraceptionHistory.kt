package com.lilyly.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

enum class ContraceptionMethod(val label: String) {
    PILL("Pill"), INJECTION("Injection"), PATCH("Patch"), RING("Ring"),
    IMPLANT("Implant"), HORMONAL_IUD("Hormonal IUD"), COPPER_IUD("Copper IUD"), OTHER("Other")
}

enum class ContraceptionChange(val label: String) {
    STARTED("Started"), STOPPED("Stopped"), REPLACED("Replaced")
}

data class DatedMethodChange(val method: ContraceptionMethod, val action: ContraceptionChange) {
    val label get() = "${method.label} · ${action.label}"
    fun toJson() = JSONObject().put("method", method.name).put("action", action.name)
}

internal fun readMethodChanges(raw: JSONArray?): List<DatedMethodChange> {
    if (raw == null) return emptyList()
    val methods = ContraceptionMethod.entries.associateBy { it.name }
    val actions = ContraceptionChange.entries.associateBy { it.name }
    return (0 until raw.length()).mapNotNull { i ->
        val row = raw.optJSONObject(i) ?: return@mapNotNull null
        val method = methods[row.optString("method")] ?: return@mapNotNull null
        val action = actions[row.optString("action")] ?: return@mapNotNull null
        DatedMethodChange(method, action)
    }.distinct()
}

internal fun contraceptionTimeline(logs: List<CycleLog>): List<Pair<LocalDate, CycleLog>> = logs
    .filter { it.methodChanges.isNotEmpty() || it.contraceptionOnDate != CycleContraception.NOT_RECORDED }
    .mapNotNull { row -> runCatching { LocalDate.parse(row.date) }.getOrNull()?.let { it to row } }
    .sortedByDescending { it.first }

@Composable
internal fun MethodChangePicker(changes: List<DatedMethodChange>, onChange: (List<DatedMethodChange>) -> Unit) {
    var method by rememberSaveable { mutableStateOf(ContraceptionMethod.PILL) }
    var action by rememberSaveable { mutableStateOf(ContraceptionChange.STARTED) }
    var pickMethod by remember { mutableStateOf(false) }
    var pickAction by remember { mutableStateOf(false) }
    Text("Method changes", style=MaterialTheme.typography.titleMedium)
    Text("Record a start, stop, or replacement as it happened. This does not tell you whether a method is active or effective.", style=MaterialTheme.typography.bodySmall)
    Box {
        OutlinedButton(onClick={pickMethod=true}) { Text("Method · ${method.label}") }
        DropdownMenu(expanded=pickMethod,onDismissRequest={pickMethod=false}) {
            ContraceptionMethod.entries.forEach { candidate ->
                DropdownMenuItem(text={Text(candidate.label)},onClick={method=candidate;pickMethod=false})
            }
        }
    }
    Box {
        OutlinedButton(onClick={pickAction=true}) { Text("Change · ${action.label}") }
        DropdownMenu(expanded=pickAction,onDismissRequest={pickAction=false}) {
            ContraceptionChange.entries.forEach { candidate ->
                DropdownMenuItem(text={Text(candidate.label)},onClick={action=candidate;pickAction=false})
            }
        }
    }
    val row = DatedMethodChange(method,action)
    TextButton(onClick={onChange(changes+row)},enabled=row !in changes) { Text("Add method change") }
    changes.forEach { value ->
        Column {
            Text(value.label)
            TextButton(onClick={onChange(changes-value)}) { Text("Remove ${value.method.label.lowercase()} ${value.action.label.lowercase()} record") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContraceptionTimelineSheet(logs: List<CycleLog>, today: LocalDate, onEdit: (LocalDate) -> Unit, onClose: () -> Unit) {
    val dayRows = contraceptionTimeline(logs).filter { !it.first.isAfter(today) }
    ModalBottomSheet(onDismissRequest=onClose, sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxHeight(.88f).padding(horizontal=20.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("Contraception timeline", Modifier.weight(1f), style=MaterialTheme.typography.headlineSmall)
                TextButton(onClick=onClose) { Text("Close") }
            }
            Text("Only what you recorded. Gaps don’t imply a stop or that a method was in use.",style=MaterialTheme.typography.bodySmall)
            TextButton(onClick={onEdit(today)}) { Text("Record a change today") }
            LazyColumn(Modifier.weight(1f).testTag("contraception-timeline"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(dayRows.isEmpty()) item { Text("Nothing on this timeline yet. To record an earlier change, open that date in the Cycle calendar.") }
                items(dayRows,key={it.first.toString()}) { (date, log) ->
                    Text(date.toString(),style=MaterialTheme.typography.titleMedium)
                    log.methodChanges.forEach { Text(it.label) }
                    if(log.contraceptionOnDate != CycleContraception.NOT_RECORDED) Text("Daily note · ${log.contraceptionOnDate.label}")
                    TextButton(onClick={onEdit(date)}) { Text("Edit log for $date") }
                    HorizontalDivider()
                }
            }
        }
    }
}
