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
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

internal enum class FertilityRecordFilter(val label: String) { ALL("All"), TEMPERATURE("Temperatures"), TESTS("Home tests") }

internal fun fertilityRecordLines(log: CycleLog, filter: FertilityRecordFilter): List<String> = buildList {
    if(filter!=FertilityRecordFilter.TESTS && log.wakingTemperature.isNotBlank() && validWakingTemperature(log.wakingTemperature))
        add("Waking temperature · ${log.wakingTemperature} °C")
    if(filter!=FertilityRecordFilter.TEMPERATURE)addAll(log.recordedHomeTests())
}

internal fun fertilityRows(logs: List<CycleLog>, month: YearMonth, today: LocalDate, filter: FertilityRecordFilter) =
    logs.mapNotNull { log ->
        val date=runCatching {LocalDate.parse(log.date)}.getOrNull() ?: return@mapNotNull null
        val lines=fertilityRecordLines(log,filter)
        if(date<=today && YearMonth.from(date)==month && lines.isNotEmpty()) date to lines else null
    }.distinctBy {it.first}.sortedByDescending {it.first}

@OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
@Composable
internal fun FertilityRecordsSheet(logs: List<CycleLog>, today: LocalDate, initialMonth: YearMonth, onEdit: (LocalDate)->Unit, onClose: ()->Unit) {
    val thisMonth=YearMonth.from(today)
    var monthText by rememberSaveable {mutableStateOf(minOf(initialMonth,thisMonth).toString())}
    var filter by rememberSaveable {mutableStateOf(FertilityRecordFilter.ALL)}
    val month=YearMonth.parse(monthText)
    val rows=fertilityRows(logs,month,today,filter)
    ModalBottomSheet(onDismissRequest=onClose,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        LazyColumn(Modifier.fillMaxHeight(.88f).padding(horizontal=20.dp).testTag("fertility-records"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth()) {
                    Text("Temperatures & tests",Modifier.weight(1f),style=MaterialTheme.typography.headlineSmall)
                    TextButton(onClick=onClose) {Text("Close")}
                }
                Text("Only results and readings you entered. Missing dates are not negative tests, and these records don’t confirm ovulation or pregnancy.",style=MaterialTheme.typography.bodySmall)
            }
            item {
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),style=MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick={monthText=month.minusMonths(1).toString()}) {Text("Earlier month")}
                    TextButton(enabled=month<thisMonth,onClick={monthText=month.plusMonths(1).toString()}) {Text("Later month")}
                    TextButton(onClick={monthText=thisMonth.toString()}) {Text("This month")}
                }
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FertilityRecordFilter.entries.forEach {choice -> FilterChip(filter==choice,{filter=choice},label={Text(choice.label)})}
                }
            }
            if(rows.isEmpty())item {Text("Nothing recorded for this view. Try a different month or open a date in the Cycle calendar.")}
            items(rows,key={it.first.toString()}) { (date,lines) ->
                Text(date.toString(),style=MaterialTheme.typography.titleMedium)
                lines.forEach {Text(it)}
                TextButton(onClick={onEdit(date)}) {Text("Open log for $date")}
                HorizontalDivider()
            }
        }
    }
}
