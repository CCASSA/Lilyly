package com.lilyly.app

import android.Manifest
import android.app.TimePickerDialog
import android.app.DatePickerDialog
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.time.LocalDateTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationTab(store:AppStore) {
    val context=LocalContext.current
    var editing by rememberSaveable {mutableStateOf<String?>(null)}
    var entry by rememberSaveable {mutableStateOf<String?>(null)}
    var stockId by rememberSaveable {mutableStateOf<String?>(null)}
    var day by rememberSaveable {mutableStateOf(LocalDate.now().toString())}
    var history by rememberSaveable {mutableStateOf(false)}
    var archived by rememberSaveable {mutableStateOf(false)}
    var message by remember {mutableStateOf("")}
    var delete by remember {mutableStateOf<MedicationLog?>(null)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {granted ->
        message=if(granted) "Notifications allowed. Turn on reminders for each scheduled medication you want to hear about." else "Notifications are off. You can allow them in Android notification settings."
        MedicationReminders.schedule(context,store.medications,store.medicationLogs)
    }
    LazyColumn(Modifier.testTag("medication-cabinet"),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=30.dp)) {
        item {
            Text("Your apothecary",style=MaterialTheme.typography.headlineMedium)
            Text("A quiet place to keep the schedule you were prescribed. Lilyly never changes your dose.",style=MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(!history,{history=false},label={Text("Daily care")})
                FilterChip(history,{history=true},label={Text("History")})
                TextButton(onClick={editing=Medication().toJson().toString()}) {Text("Add medication")}
            }
        }
        if(!history) {
            item {
                TextButton(onClick={val d=LocalDate.parse(day);DatePickerDialog(context,{_,y,m,n -> day=LocalDate.of(y,m+1,n).toString()},d.year,d.monthValue-1,d.dayOfMonth).apply {datePicker.maxDate=System.currentTimeMillis()}.show()}) {Text("Care for $day")}
                Text("Tap a status to record it, or reopen it to correct a log. Blank means unrecorded.",style=MaterialTheme.typography.bodySmall)
            }
            items(store.medications.filter {it.active || archived},key={it.id}) {med ->
                Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {Text(med.name,style=MaterialTheme.typography.titleLarge);Text(med.dose,style=MaterialTheme.typography.bodyMedium)}
                        TextButton(onClick={editing=med.toJson().toString()},modifier=Modifier.testTag("edit-medication-${med.id}")) {Text("Edit")}
                    }
                    if(!med.active) Text("Archived · history kept")
                    else if(med.asNeeded) TextButton(onClick={entry=MedicationLog(medicationId=med.id,dateTime=LocalDate.parse(day).atTime(java.time.LocalTime.now()).toString(),status="PRN").toJson().toString()}) {Text("Record as needed")}
                    else {
                        val selectedDay = LocalDate.parse(day)
                        val scheduled = medicationTimesOn(med, selectedDay)
                        val logged = store.medicationLogs.filter { it.medicationId == med.id }
                            .mapNotNull { log -> runCatching { LocalDateTime.parse(log.scheduledFor) }.getOrNull()
                                ?.takeIf { it.toLocalDate() == selectedDay }?.let { it.toLocalTime() to log } }.toMap()
                        val allTimes = (scheduled + logged.keys).distinct().sorted()
                        if (scheduled.isEmpty()) Text(
                            when {
                                MedicationDateRange.from(med) == null -> "Edit to correct the schedule dates."
                                !medicationScheduleIsValid(med) -> "Edit to add valid schedule dates and times."
                                MedicationDateRange.from(med)?.contains(selectedDay) == false -> "Outside the saved schedule dates."
                                med.repeatIntervalDays != null -> "No scheduled time on this date."
                                else -> "No schedule recorded for this weekday."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        allTimes.forEach { time ->
                            val at = selectedDay.atTime(time).toString()
                            val log = logged[time]
                            TextButton(onClick = {
                                entry = (log ?: MedicationLog(medicationId=med.id, scheduledFor=at,
                                    dateTime=selectedDay.atTime(java.time.LocalTime.now()).toString())).toJson().toString()
                            }) { Text("$time · ${log?.status ?: "Not recorded"}") }
                        }
                    }
                    if(med.remaining>=0) Text("${med.remaining} doses left · manually counted${if(med.remaining<=med.refillAt) " · refill check" else ""}",color=MaterialTheme.colorScheme.primary)
                    TextButton(onClick={stockId=med.id},modifier=Modifier.testTag("stock-${med.id}")) {Text("Count & refill history")}
                    if(med.reason.isNotBlank()) Text(med.reason,style=MaterialTheme.typography.bodySmall)
                    if(med.active && !med.asNeeded && (med.scheduleStart.isNotEmpty() || med.scheduleEnd.isNotEmpty())) {
                        MedicationDateRange.from(med)?.let { range ->
                            val window = when {
                                range.start != null && range.end != null -> "${scheduleDateLabel(range.start)} to ${scheduleDateLabel(range.end)}"
                                range.start != null -> "From ${scheduleDateLabel(range.start)}"
                                range.end != null -> "Through ${scheduleDateLabel(range.end)}"
                                else -> ""
                            }
                            Text("Schedule dates · $window", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if(med.reminders && med.active && !med.asNeeded) Text("Approximate reminders · ${medicationRecurrenceLabel(med)}",style=MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                }
            }
            item {
                if(store.medications.isEmpty()) Text("Your cabinet is waiting. Add a medication to keep its schedule, notes and history together.")
                TextButton(onClick={archived=!archived}) {Text(if(archived) "Hide archived medications" else "Show archived medications")}
                Text("Reminders",style=MaterialTheme.typography.titleLarge)
                Text("Android may delay notifications, especially with battery restrictions. They are a prompt to review your schedule, not a precise alarm. Names and doses stay out of the notification.",style=MaterialTheme.typography.bodySmall)
                TextButton(onClick={if(Build.VERSION.SDK_INT>=33)permission.launch(Manifest.permission.POST_NOTIFICATIONS) else message=if(MedicationReminders.enabled(context)) "Notifications are allowed." else "Enable Lilyly in Android notification settings."}) {Text("Allow notifications")}
                TextButton(onClick={context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))}) {Text("Android notification settings")}
                TextButton(onClick={if(MedicationReminders.enabled(context)) {MedicationReminders.notify(context);message="Test notification requested; check your notification shade."} else message="Notifications are disabled in Android settings."}) {Text("Send a test reminder")}
                if(message.isNotBlank())Text(message)
            }
        } else {
            if(store.medicationLogs.isEmpty()) item {Text("Your care history will grow here as you record it.")}
            items(store.medicationLogs.sortedByDescending {it.dateTime},key={it.id}) {log ->
                Column {
                    Text(store.medications.firstOrNull {it.id==log.medicationId}?.name ?: "Medication",style=MaterialTheme.typography.titleMedium)
                    Text("${log.dateTime.take(16).replace('T',' ')} · ${log.status}")
                    if(log.scheduledFor.isNotBlank())Text("Scheduled ${log.scheduledFor.replace('T',' ')}",style=MaterialTheme.typography.bodySmall)
                    if(log.notes.isNotBlank())Text(log.notes)
                    Row {TextButton(onClick={entry=log.toJson().toString()}) {Text("Correct entry")};TextButton(onClick={delete=log}) {Text("Remove entry")}}
                    HorizontalDivider()
                }
            }
        }
    }
    editing?.let {raw ->
        val med=Medication.fromJson(org.json.JSONObject(raw))
        fun change(value:Medication) {editing=value.toJson().toString()}
        var count by rememberSaveable(med.id) {mutableStateOf(if(med.remaining<0) "" else med.remaining.toString())}
        var threshold by rememberSaveable(med.id) {mutableStateOf(med.refillAt.toString())}
        var showDays by rememberSaveable(med.id) { mutableStateOf(false) }
        AlertDialog(onDismissRequest={editing=null},title={Text("Your medication")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(med.name,{change(med.copy(name=it))},label={Text("Medication name")})
            OutlinedTextField(med.dose,{change(med.copy(dose=it))},label={Text("Prescribed dose · your words")})
            Row {Checkbox(med.asNeeded,{change(med.copy(asNeeded=it))});Text("As needed (PRN)")}
            if(!med.asNeeded) {
                FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    FilterChip(med.repeatIntervalDays == null, { change(med.copy(repeatIntervalDays = null)) }, label={Text("Weekdays")})
                    FilterChip(med.repeatIntervalDays != null, {
                        if (med.repeatIntervalDays == null) change(med.copy(repeatIntervalDays = ""))
                    }, label={Text("Every few days")})
                }
                if (med.repeatIntervalDays == null) {
                    TextButton(onClick = { showDays = !showDays }) { Text("Schedule days · ${medicationDaysLabel(med.scheduleDays)}") }
                } else {
                    val focus = LocalFocusManager.current
                    val keyboard = LocalSoftwareKeyboardController.current
                    OutlinedTextField(med.repeatIntervalDays,
                        { value -> if (value.all(Char::isDigit)) change(med.copy(repeatIntervalDays = value.take(3))) },
                        label={Text("Number of days between repeats")},
                        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number,imeAction=ImeAction.Done),
                        keyboardActions=KeyboardActions(onDone={keyboard?.hide();focus.clearFocus()}),
                        singleLine=true, isError=medicationInterval(med.repeatIntervalDays) == null,
                        supportingText={Text("Enter the schedule you were given (2–365 days). Repeats start on the date you choose.")})
                }
                if (showDays && med.repeatIntervalDays == null) {
                    Text("Use the days you were given, not a schedule suggested by Lilyly.", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayOfWeek.values().forEach { weekday ->
                            FilterChip(weekday.value in med.scheduleDays, {
                                val dayNumber = weekday.value
                                change(med.copy(scheduleDays = if (dayNumber in med.scheduleDays) med.scheduleDays - dayNumber else med.scheduleDays + dayNumber))
                            }, label = { Text(weekday.getDisplayName(TextStyle.FULL, Locale.ENGLISH)) })
                        }
                    }
                    TextButton(onClick = { change(med.copy(scheduleDays = allMedicationDays)) }) { Text("Select every day") }
                    if (med.scheduleDays.isEmpty()) Text("Select at least one weekday.", color = MaterialTheme.colorScheme.error)
                }
                OutlinedTextField(med.time,{change(med.copy(time=it))},label={Text("Times on scheduled days · 08:00, 20:00")},isError=!validMedicationTimes(med.time))
                Text(if (med.repeatIntervalDays == null) "Optional schedule dates" else "Schedule dates · start required", style = MaterialTheme.typography.labelLarge)
                Text("Dates include the first and last day. Changing them keeps your existing logs.", style = MaterialTheme.typography.bodySmall)
                if (med.repeatIntervalDays != null && med.scheduleStart.isEmpty()) Text(
                    "Choose the first scheduled date to use an interval.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall
                )
                MedicationScheduleDateField("Start date", med.scheduleStart) { change(med.copy(scheduleStart = it)) }
                MedicationScheduleDateField("End date", med.scheduleEnd) { change(med.copy(scheduleEnd = it)) }
                if (MedicationDateRange.from(med) == null) Text(
                    "Choose valid dates with the end on or after the start.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall
                )
                Row {Checkbox(med.reminders,{change(med.copy(reminders=it))});Text("Request reminders")}
            }
            OutlinedTextField(count,{count=it},label={Text("Doses left · optional manual count")})
            OutlinedTextField(threshold,{threshold=it},label={Text("Refill check at this count")})
            Text("Update the count after taking or refilling. Lilyly does not infer quantities from your prescribed dose.",style=MaterialTheme.typography.bodySmall)
            OutlinedTextField(med.reason,{change(med.copy(reason=it))},label={Text("Notes")})
            Row {Checkbox(med.active,{change(med.copy(active=it))});Text("Active · uncheck to archive")}
        }},confirmButton={TextButton(enabled=med.name.isNotBlank() && (med.asNeeded || (validMedicationTimes(med.time) && medicationScheduleIsValid(med))) && (count.isBlank() || (count.toIntOrNull() ?: -1) in 0..100000) && (threshold.toIntOrNull() ?: -1) in 0..100000,onClick={
            val next=count.toIntOrNull() ?: -1
            val saved=med.copy(name=med.name.trim(),refillAt=threshold.toInt())
            store.addMedication(if(next==med.remaining) saved else recordStock(saved,next,if(next<0) StockUpdate.CLEARED else StockUpdate.COUNT))
            editing=null
        }) {Text("Save medication")}},dismissButton={TextButton(onClick={editing=null}) {Text("Cancel")}})
    }
    stockId?.let {id ->
        store.medications.firstOrNull {it.id==id}?.let {med ->
            var count by rememberSaveable(id) {mutableStateOf("")}
            var refill by rememberSaveable(id) {mutableStateOf(false)}
            val parsed=count.toIntOrNull()?.takeIf {it in 0..100000}
            AlertDialog(onDismissRequest={stockId=null},title={Text("Count & refill history")},text={
                LazyColumn(Modifier.testTag("stock-history"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(med.name,style=MaterialTheme.typography.titleMedium)
                        if(med.remaining>=0)Text("Last count · ${med.remaining} doses")
                        Text("Enter the total you counted. Saving a count does not change your prescription, reminders, or dose logs.",style=MaterialTheme.typography.bodySmall)
                        if(med.active) {
                            OutlinedTextField(count,{count=it.take(6)},label={Text("Total doses counted")},singleLine=true,modifier=Modifier.fillMaxWidth())
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                FilterChip(!refill,{refill=false},label={Text("Manual count")})
                                FilterChip(refill,{refill=true},label={Text("Refill")})
                            }
                        }
                    }
                    if(med.stockHistory.isEmpty()) item {Text("Earlier counts have no saved dates. New counts will appear here.")}
                    items(med.stockHistory.asReversed()) {row ->
                        val recorded=row.recordedAt.take(16).replace('T',' ')
                        Text(if(row.count<0) "$recorded · Count cleared" else "$recorded · ${row.update.label} · ${row.count} doses")
                    }
                }
            },confirmButton={
                if(med.active)TextButton(enabled=parsed!=null,onClick={
                    if(parsed!=null)store.addMedication(recordStock(med,parsed,if(refill) StockUpdate.REFILL else StockUpdate.COUNT))
                    stockId=null
                }) {Text("Save count")}
            },dismissButton={TextButton(onClick={stockId=null}) {Text("Close")}})
        }
    }
    entry?.let {raw ->
        val log=MedicationLog.fromJson(org.json.JSONObject(raw))
        AlertDialog(onDismissRequest={entry=null},title={Text("Record your care")},text={Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(store.medications.firstOrNull {it.id==log.medicationId}?.name ?: "Medication")
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {listOf("Taken","Late","Skipped","PRN").forEach {status -> FilterChip(log.status==status,{entry=log.copy(status=status).toJson().toString()},label={Text(status)})}}
            val recorded=runCatching {LocalDateTime.parse(log.dateTime)}.getOrDefault(LocalDateTime.now())
            Text("Recorded at",style=MaterialTheme.typography.labelLarge)
            Row {
                TextButton(onClick={DatePickerDialog(context,{_,y,m,d -> entry=log.copy(dateTime=recorded.withYear(y).withMonth(1).withDayOfMonth(1).withMonth(m+1).withDayOfMonth(d).toString()).toJson().toString()},recorded.year,recorded.monthValue-1,recorded.dayOfMonth).apply {datePicker.maxDate=System.currentTimeMillis()}.show()}) {Text(recorded.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")))}
                TextButton(onClick={TimePickerDialog(context,{_,h,m -> entry=log.copy(dateTime=recorded.withHour(h).withMinute(m).withSecond(0).withNano(0).toString()).toJson().toString()},recorded.hour,recorded.minute,true).show()}) {Text(recorded.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")))}
            }
            OutlinedTextField(log.notes,{entry=log.copy(notes=it).toJson().toString()},label={Text("Optional note")})
        }},confirmButton={TextButton(enabled=runCatching {LocalDateTime.parse(log.dateTime)<=LocalDateTime.now()}.getOrDefault(false),onClick={store.addMedicationLog(log);entry=null}) {Text("Save entry")}},dismissButton={TextButton(onClick={entry=null}) {Text("Cancel")}})
    }
    delete?.let {log ->AlertDialog(onDismissRequest={delete=null},title={Text("Remove this entry?")},text={Text("Only this log entry will be removed. Your medication and other history remain.")},confirmButton={TextButton(onClick={store.removeMedicationLog(log.id);delete=null}) {Text("Remove")}},dismissButton={TextButton(onClick={delete=null}) {Text("Cancel")}})}
}

private fun scheduleDateLabel(date: LocalDate): String =
    date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM))

@Composable
private fun MedicationScheduleDateField(label: String, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val date = medicationScheduleDate(value)
    val display = date?.let(::scheduleDateLabel)
        ?: if (value.isEmpty()) "Not set" else "Invalid"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(
            onClick = {
                val seed = date ?: LocalDate.now()
                DatePickerDialog(context, { _, year, month, day ->
                    onChange(LocalDate.of(year, month + 1, day).toString())
                }, seed.year, seed.monthValue - 1, seed.dayOfMonth).show()
            },
            modifier = Modifier.weight(1f).testTag("medication-${if (label == "Start date") "start" else "end"}-date")
        ) { Text("$label · $display") }
        if (value.isNotEmpty()) TextButton(onClick = { onChange("") }) { Text("Clear ${label.lowercase(Locale.ROOT)}") }
    }
}
