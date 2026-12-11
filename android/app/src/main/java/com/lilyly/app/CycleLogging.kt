package com.lilyly.app

import android.app.DatePickerDialog
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DailyLogSheet(store: AppStore, date: LocalDate, onClose: () -> Unit, openMethodChanges: Boolean = false, openSymptoms: Boolean = false, fertilityFocus: FertilityRecordFilter? = null) {
    val language=observationLanguage()
    val existing = store.cycleLogs.firstOrNull { it.date == date.toString() }
    // JSON-backed saveable draft survives Activity recreation without writing until Save.
    var draft by rememberSaveable(date.toString()) { mutableStateOf((existing?.copy() ?: CycleLog(date = date.toString())).toJson().toString()) }
    val log = remember(draft) { CycleLog.fromJson(JSONObject(draft)) }
    val intensityNames = remember(log.selections, language) {
        val selectedNames = log.selections.associateWith(language::label)
        val counts = selectedNames.values.groupingBy { it }.eachCount()
        selectedNames.mapValues { (label, visible) -> if ((counts[visible] ?: 0) > 1 && visible != label) "$visible ($label)" else visible }
    }
    fun update(value: CycleLog) { draft = value.toJson().toString() }
    var temperature by rememberSaveable(date.toString()) { mutableStateOf(existing?.wakingTemperature.orEmpty()) }
    val validTemperature=temperature.isBlank() || validWakingTemperature(temperature)
    fun saveDay() {store.upsertCycle(log.copy(wakingTemperature=temperature.trim().replace(',','.')));onClose()}
    var browseSymptoms by rememberSaveable(date.toString()) { mutableStateOf(openSymptoms) }
    var details by rememberSaveable { mutableStateOf(false) }
    var showIntensity by rememberSaveable(date.toString()) { mutableStateOf(false) }
    var expandedIntensity by rememberSaveable(date.toString()) { mutableStateOf<String?>(null) }
    val testsFirst = fertilityFocus != null && fertilityFocus != FertilityRecordFilter.TEMPERATURE
    val temperatureFirst = fertilityFocus != null && fertilityFocus != FertilityRecordFilter.TESTS
    var testsExpanded by rememberSaveable(date.toString()) { mutableStateOf(testsFirst) }
    var startExpanded by rememberSaveable(date.toString()) { mutableStateOf(false) }
    var contraceptionExpanded by rememberSaveable(date.toString()) { mutableStateOf(openMethodChanges) }
    var custom by rememberSaveable { mutableStateOf("") }
    var confirmClose by remember { mutableStateOf(false) }
    var confirmRemove by rememberSaveable(date.toString()) { mutableStateOf(false) }
    val initial = remember(date) { (existing?.copy() ?: log).toJson().toString() }
    fun close() { if (draft != initial || temperature!=existing?.wakingTemperature.orEmpty()) confirmClose = true else onClose() }
    val future = date.isAfter(LocalDate.now())
    ModalBottomSheet(onDismissRequest = { close() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.94f).imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily cycle log", style = MaterialTheme.typography.headlineSmall)
                    Text(date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")), color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { close() }) { Icon(Icons.Default.Close, "Close daily log") }
            }
            LazyColumn(Modifier.weight(1f).padding(horizontal = 20.dp).testTag("daily-cycle-log"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (future) item { Text("This day is still ahead. Come back to record what actually happened.") }
                else {
                    if (temperatureFirst) item("focused-temperature") {
                        WakingTemperatureField(temperature, { temperature = it }, validTemperature)
                    }
                    if (testsFirst) item("focused-tests") {
                        HomeTestsEditor(log, testsExpanded, { testsExpanded = !testsExpanded }, ::update)
                    }
                    if (openMethodChanges) item {
                        MethodChangePicker(log.methodChanges) { update(log.copy(methodChanges=it)) }
                    }
                    item {
                        Text("Bleeding", style = MaterialTheme.typography.titleLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("None", "Spotting", "Light", "Medium", "Heavy", "Very heavy").forEach { value ->
                                val selected = if (value == "Spotting") log.spotting else !log.spotting && log.flow == value
                                FilterChip(selected, {
                                    val period = value !in listOf("None", "Spotting")
                                    update(log.copy(flow = if (value == "Spotting") "None" else value, spotting = value == "Spotting", period = period,
                                        periodStartMark = if (period) log.periodStartMark else PeriodStartMark.AUTOMATIC))
                                }, label = { Text(value) }, leadingIcon = { Icon(Icons.Default.WaterDrop, null, Modifier.size(16.dp)) })
                            }
                        }
                    }
                    if (log.period) item {
                        TextButton(onClick = { startExpanded = !startExpanded }) {
                            Text("Period start · ${log.periodStartMark.label}")
                        }
                        if (startExpanded) {
                            Text("Correct a cycle start without changing your bleeding notes.", style = MaterialTheme.typography.bodySmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PeriodStartMark.entries.forEach { mark ->
                                    FilterChip(log.periodStartMark == mark, { update(log.copy(periodStartMark = mark)) }, label = { Text(mark.label) })
                                }
                            }
                        }
                    }
                    item {
                        Text("Choose whatever fits", style = MaterialTheme.typography.titleLarge)
                        Text("Tap to select; tap again to remove.", style = MaterialTheme.typography.bodySmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Cramps", "Fatigue", "Bloating", "Calm", "Anxious", "Headache").forEach { value ->
                                val label=language.label(value)
                                FilterChip(value in log.selections, { update(log.copy(selections = if (value in log.selections) log.selections - value else log.selections + value)) }, label = { Text(label) }, modifier = Modifier.semantics { contentDescription = label })
                            }
                        }
                        OutlinedButton(onClick = { browseSymptoms = true }, modifier = Modifier.fillMaxWidth()) { Text("Browse symptoms · ${log.selections.size} selected") }
                        Text("Periods, pregnancy, after birth, menopause, pelvic health and more.", style = MaterialTheme.typography.bodySmall)
                        ObservationCareNote(log.selections)
                        if(!browseSymptoms) ReproductiveCareNote(log.selections,store.cyclePreferences.mode=="Pregnancy")
                    }

                    if (log.selections.isNotEmpty()) {
                        item("observation-intensity-heading") {
                            TextButton(
                                onClick = { showIntensity = !showIntensity },
                                modifier = Modifier.semantics { stateDescription = if (showIntensity) "Expanded" else "Collapsed" }
                            ) { Text("Rate symptom intensity (optional)") }
                            if (showIntensity) Text(
                                "Choose how strong a selected observation felt. Leave any unrated; your ratings don’t change care messages or predictions.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (showIntensity) items(log.selections.sortedBy(language::label), key = { "observation-intensity:$it" }) { canonical ->
                            val label = intensityNames.getValue(canonical)
                            val intensity = log.observationIntensity[canonical]
                            val expanded = expandedIntensity == canonical
                            Column {
                                TextButton(
                                    onClick = { expandedIntensity = if (expanded) null else canonical },
                                    modifier = Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }
                                ) { Text("$label · ${intensity?.label ?: "Not rated"}") }
                                if (expanded) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    (listOf(null) + ObservationIntensity.entries).forEach { choice ->
                                        val choiceLabel = choice?.label ?: "Not rated"
                                        FilterChip(
                                            selected = intensity == choice,
                                            onClick = { update(log.rateObservation(canonical, choice)) },
                                            label = { Text(choiceLabel) },
                                            modifier = Modifier.semantics { contentDescription = "$label: $choiceLabel" }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(custom, { custom = it.take(60) }, label = { Text("Your own tag") }, modifier = Modifier.weight(1f), singleLine = true)
                            TextButton(onClick = { val tag = custom.trim(); if (tag.isNotEmpty()) { update(log.copy(selections = log.selections + tag)); custom = "" } }, enabled = custom.isNotBlank()) { Text("Add") }
                        }
                    }
                    item { OutlinedTextField(log.notes, { update(log.copy(notes = it)) }, label = { Text("Anything you want to remember") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                    item {
                        TextButton(onClick = { contraceptionExpanded = !contraceptionExpanded }) {
                            Text("Contraception on this date · ${log.contraceptionOnDate.label}")
                        }
                        if (contraceptionExpanded) {
                            Text("Optional. This records only this date and does not change your Cycle settings.", style = MaterialTheme.typography.bodySmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CycleContraception.entries.forEach { value ->
                                    FilterChip(log.contraceptionOnDate == value, { update(log.copy(contraceptionOnDate = value)) }, label = { Text(value.label) })
                                }
                            }
                        }
                    }
                    if (contraceptionExpanded && !openMethodChanges) item {
                        MethodChangePicker(log.methodChanges) { update(log.copy(methodChanges=it)) }
                    }
                    if (!testsFirst) item { HomeTestsEditor(log, testsExpanded, { testsExpanded = !testsExpanded }, ::update) }
                    item {
                        TextButton(onClick = { details = !details }) { Text(if (details) "Close detailed observations" else "Optional ratings, temperature & detailed notes") }
                    }
                    if (!temperatureFirst && (details || store.cyclePreferences.mode=="Trying to conceive")) item {
                        WakingTemperatureField(temperature, { temperature = it }, validTemperature)
                    }
                    if (details) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(log.ratingsRecorded, { update(log.copy(ratingsRecorded = it)) })
                                Text("Include my ratings in trends")
                            }
                            Text("Enable only when these ratings reflect your day.", style = MaterialTheme.typography.bodySmall)
                            listOf("Mood" to log.mood, "Pain" to log.pain, "Energy" to log.energy, "Libido" to log.libido).forEach { (label, value) ->
                                Text("$label · $value / 10")
                                Slider(value.toFloat(), { v -> update(when (label) {
                                    "Mood" -> log.copy(mood = v.roundToInt(), ratingsRecorded = true)
                                    "Pain" -> log.copy(pain = v.roundToInt(), ratingsRecorded = true)
                                    "Energy" -> log.copy(energy = v.roundToInt(), ratingsRecorded = true)
                                    else -> log.copy(libido = v.roundToInt())
                                }) }, valueRange = 0f..10f, steps = 9)
                            }
                        }
                        item {
                            var sleep by rememberSaveable(date.toString()) { mutableStateOf(log.sleepHours.takeIf { it > 0 && it.isFinite() }?.toString() ?: "") }
                            val valid = sleep.isBlank() || sleep.toDoubleOrNull()?.let { it.isFinite() && it in 0.0..24.0 } == true
                            OutlinedTextField(sleep, { v -> sleep = v; v.toDoubleOrNull()?.takeIf { it.isFinite() && it in 0.0..24.0 }?.let { update(log.copy(sleepHours = it)) }; if (v.isBlank()) update(log.copy(sleepHours = 0.0)) }, label = { Text("Sleep hours · 0–24") }, isError = !valid, supportingText = { if (!valid) Text("Use a number from 0 to 24. This invalid value will not be saved.") }, modifier = Modifier.fillMaxWidth())
                        }
                        item {
                            listOf("Symptoms" to log.symptoms, "Cravings" to log.cravings, "Discharge" to log.discharge, "Sex & contraception" to log.sexualActivity, "Tests" to log.testNotes, "Medication notes" to log.medicationNotes).forEach { (label, value) ->
                                OutlinedTextField(value, { v -> update(when(label) {
                                    "Symptoms" -> log.copy(symptoms = v); "Cravings" -> log.copy(cravings = v)
                                    "Discharge" -> log.copy(discharge = v); "Sex & contraception" -> log.copy(sexualActivity = v)
                                    "Tests" -> log.copy(testNotes = v); else -> log.copy(medicationNotes = v)
                                }) }, label = { Text(label) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
                            }
                            Text("Medication taken/skipped records live in Sanctuary and appear in your daily summary here.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (existing != null && (existing.hasDailyCycleContent() || !existing.pregnancyNote.hasText())) {
                        item("remove-daily-log") {
                            TextButton(onClick={confirmRemove=true}) {
                                Text("Remove saved daily log", color=MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
            if (!future) Button(enabled=validTemperature,onClick = { saveDay() }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) { Text("Save this day") }
        }
    }
    if (browseSymptoms && !future) SymptomPicker("Cycle symptoms",
        if(openSymptoms || store.cyclePreferences.mode=="Pregnancy") cycleTrackingGroups.sortedBy { when(it.id) {"preg-early" -> 0; "preg-digestion" -> 1; "preg-body" -> 2; "preg-warning" -> 3; else -> if(it.id.startsWith("preg-")) 4 else 5} } else cycleTrackingGroups,
        log.selections,
        previous = store.cycleLogs.flatMap { it.selections }.toSet(),
        onChange = { update(log.copy(selections = it)) }, onClose = { browseSymptoms = false },
        showReproductiveCare = true, pregnancyContext = store.cyclePreferences.mode=="Pregnancy",
        recent = recentObservationLabels(store.cycleLogs.mapNotNull { row ->
            runCatching {LocalDate.parse(row.date)}.getOrNull()?.let {it to row.selections}
        },date.minusDays(1)),catalog="cycle", pins=store.pinnedObservations("cycle"),
        onTogglePin={store.toggleObservationPin("cycle",it)})
    if (confirmRemove && existing != null) AlertDialog(
        onDismissRequest={confirmRemove=false},
        title={Text("Remove the daily log for $date?")},
        text={Text(
            "This removes this date’s Cycle details, including symptoms, test results and unsaved edits. " +
                "Pregnancy notebook notes, other dates and other Lilyly records stay. Copies already exported or backed up won’t change."
        )},
        confirmButton={TextButton(onClick={store.removeDailyCycleLog(date.toString()); onClose()}) {
            Text("Remove daily log",color=MaterialTheme.colorScheme.error)
        }},
        dismissButton={TextButton(onClick={confirmRemove=false}) {Text("Keep daily log")}}
    )
    if (confirmClose) AlertDialog(onDismissRequest = { confirmClose = false }, title = { Text("Keep this moment?") }, text = { Text("Your changes have not been saved yet.") }, confirmButton = { TextButton(enabled=validTemperature,onClick = { saveDay() }) { Text("Save & close") } }, dismissButton = { TextButton(onClick = onClose) { Text("Discard changes") } })
}

@Composable
private fun WakingTemperatureField(value: String, onChange: (String) -> Unit, valid: Boolean) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    OutlinedTextField(value, {onChange(it.take(10))}, label = {Text("Waking temperature (°C)")}, singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); focus.clearFocus() }),
        isError = !valid, supportingText = {
            Text(if (valid) "Optional. Enter your measured reading; leave blank if unknown." else "Use a Celsius reading from 25 to 50 with up to two decimal places.")
        }, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun HomeTestsEditor(log: CycleLog, expanded: Boolean, toggle: () -> Unit, update: (CycleLog) -> Unit) {
    TextButton(onClick = toggle, modifier = Modifier.semantics {
        stateDescription = if (expanded) "Expanded" else "Collapsed"
    }) {
        val count = log.recordedHomeTests().size
        Text(if (count == 0) "Home test results" else "Home test results · $count recorded")
    }
    if (expanded) {
        Text("Optional results as you read them. These do not change Cycle mode or estimates.", style = MaterialTheme.typography.bodySmall)
        HomeTestChoices("Pregnancy test", log.pregnancyTest) { update(log.copy(pregnancyTest = it)) }
        HomeTestChoices("Ovulation test", log.ovulationTest) { update(log.copy(ovulationTest = it)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeTestChoices(label: String, selected: HomeTestResult, onSelect: (HomeTestResult) -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HomeTestResult.entries.forEach { result ->
            FilterChip(
                selected == result, { onSelect(result) }, label = { Text(result.label) },
                modifier = Modifier.semantics { contentDescription = "$label: ${result.label}" }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CycleSettingsSheet(store: AppStore, onClose: () -> Unit) {
    var length by rememberSaveable { mutableStateOf(store.cyclePreferences.length) }
    var period by rememberSaveable { mutableStateOf(store.cyclePreferences.periodLength) }
    var luteal by rememberSaveable { mutableStateOf(store.cyclePreferences.lutealLength) }
    var pms by rememberSaveable { mutableStateOf(store.cyclePreferences.pmsDays) }
    var mode by rememberSaveable { mutableStateOf(store.cyclePreferences.mode) }
    var contraception by rememberSaveable { mutableStateOf(store.cyclePreferences.contraception) }
    var history by rememberSaveable { mutableStateOf(store.cyclePreferences.useHistory) }
    var dueDate by rememberSaveable { mutableStateOf(store.cyclePreferences.pregnancyDueDate) }
    val context = LocalContext.current
    val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy")
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().testTag("cycle-settings"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("Your rhythm, your settings", style = MaterialTheme.typography.headlineSmall) }
            item {
                Text("Mode")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("Cycle", "Trying to conceive", "Pregnancy").forEach { FilterChip(mode == it, { mode = it }, label = { Text(it) }) } }
                Text("Pregnancy pauses predictions. Trying to conceive adds quick access to temperatures and tests. Calendar estimates cannot confirm ovulation and should not be used as contraception.", style = MaterialTheme.typography.bodySmall)
            }
            if (mode == "Pregnancy") item {
                Text("Pregnancy due date", style = MaterialTheme.typography.titleMedium)
                Text("Optional. Save a date you already know. Lilyly does not calculate a due date from your logs or test results.", style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    val selected = storedDueDate(dueDate) ?: LocalDate.now()
                    DatePickerDialog(context, { _, y, m, d ->
                        dueDate = LocalDate.of(y, m + 1, d).toString()
                    }, selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
                        datePicker.minDate = LocalDate.of(1900, 1, 1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        datePicker.maxDate = LocalDate.of(2100, 12, 31).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }.show()
                }) { Text(storedDueDate(dueDate)?.let { "Change due date · ${it.format(dateFormat)}" } ?: "Set a due date") }
                if (dueDate.isNotEmpty()) TextButton(onClick = { dueDate = "" }) { Text("Clear due date") }
                Text("The date stays private in Cycle and is hidden in other modes.", style = MaterialTheme.typography.bodySmall)
            }
            item {
                Text("Contraception context")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("None", "Barrier", "Hormonal", "Copper IUD", "Other").forEach { FilterChip(contraception == it, { contraception = it }, label = { Text(it) }) } }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(history, { history = it }); Text("Learn length from recorded periods", modifier = Modifier.padding(start = 8.dp)) }
                Text("Missing bleeding days within 10 days are grouped into one episode. Review sparse logs before relying on an estimate.", style = MaterialTheme.typography.bodySmall)
            }
            item { DayStepper("Usual cycle length", length, 15..90) { length = it } }
            item { DayStepper("Usual period length", period, 1..10) { period = it } }
            item { DayStepper("Assumed luteal length", luteal, 10..18) { luteal = it } }
            item { DayStepper("Premenstrual reminder window", pms, 1..10) { pms = it } }
            item {
                Text("These assumptions guide estimates, not medical conclusions. No health data leaves your device for these calculations.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { store.updateCyclePreferences(CyclePreferences(length, period, luteal, pms, mode, contraception, history, dueDate)); onClose() }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text("Save settings") }
            }
        }
    }
}

@Composable
private fun DayStepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(label); Text("$value days", color = MaterialTheme.colorScheme.primary) }
        IconButton(onClick = { onChange(value - 1) }, enabled = value > range.first) { Icon(Icons.Default.Remove, "Decrease $label") }
        IconButton(onClick = { onChange(value + 1) }, enabled = value < range.last) { Icon(Icons.Default.Add, "Increase $label") }
    }
}
