package com.lilyly.app

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Switch
import org.json.JSONObject
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SanctuaryScreen(store: AppStore, initialTab: String = "Check-in", onJournal: (JournalEntry)->Unit = {}, onInsights:()->Unit = {}) {
    var tab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    Column(Modifier.padding(horizontal = 16.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Check-in", "My Mind", "Medication", "Therapy", "Support", "Patterns").forEach { item ->
                FilterChip(selected = tab == item, onClick = { if(item=="Patterns") onInsights() else tab = item }, label = { Text(item) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f)) {
            when (tab) {
                "Check-in" -> MentalCheckInTab(store)
                "My Mind" -> MentalProfileTab(store)
                "Medication" -> MedicationTab(store)
                "Therapy" -> TherapyTab(store,onJournal)
                "Support" -> SafetyTab(store)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MentalCheckInTab(store: AppStore) {
    val language=observationLanguage()
    var draft by rememberSaveable { mutableStateOf(MentalCheckIn(detailedRatings = false).toJson().toString()) }
    var check by remember { mutableStateOf(MentalCheckIn.fromJson(JSONObject(draft))) }
    androidx.compose.runtime.LaunchedEffect(check) { draft = check.toJson().toString() }
    var browseSymptoms by rememberSaveable { mutableStateOf(false) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f).testTag("sanctuary-check-in"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = .12f)), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("How are you, really?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("A quick record for you — not a diagnosis, score or judgement.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Text("Choose whatever fits", style = MaterialTheme.typography.titleLarge)
            Text("There is room for more than one feeling.", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Calm", "Happy", "Anxious", "Sad", "Overwhelmed", "Tired").forEach { feeling ->
                    FilterChip(feeling in check.feelings, {
                        saved = false
                        check = check.copy(feelings = if (feeling in check.feelings) check.feelings - feeling else check.feelings + feeling)
                    }, label = { Text(language.label(feeling)) })
                }
            }
            androidx.compose.material3.OutlinedButton(onClick = { browseSymptoms = true }, modifier = Modifier.fillMaxWidth()) { Text("Browse symptoms · ${check.feelings.size} selected") }
            Text("Open OCD, MDD, ADHD, autism, anxiety, trauma and other groups—or search.", style = MaterialTheme.typography.bodySmall)
            ObservationCareNote(check.feelings)
            BotanicalDivider()
            TextButton(onClick = { detail = !detail }) { Text(if (detail) "Close deeper check-in" else "Optional symptom ratings") }
        }
        if (detail) {
            item {
                Row { Switch(check.detailedRatings, { check = check.copy(detailedRatings = it) }); Text("Record these ratings", modifier = Modifier.padding(12.dp)) }
                Text("Turn on when the values reflect how you feel. They are not inferred from the words you chose.", style = MaterialTheme.typography.bodySmall)
            }
        item { MentalSlider("Mood", check.mood) { check = check.copy(mood = it) } }
        item { MentalSlider("Anxiety", check.anxiety) { check = check.copy(anxiety = it) } }
        item { MentalSlider("Energy", check.energy) { check = check.copy(energy = it) } }
        item { MentalSlider("Irritability", check.irritability) { check = check.copy(irritability = it) } }
        item { MentalSlider("Emptiness", check.emptiness) { check = check.copy(emptiness = it) } }
        item { MentalSlider("Dissociation", check.dissociation) { check = check.copy(dissociation = it) } }
        item { MentalSlider("Intrusive thoughts", check.intrusiveThoughts) { check = check.copy(intrusiveThoughts = it) } }
        item { MentalSlider("Self-harm urge", check.selfHarmUrge) { check = check.copy(selfHarmUrge = it) } }
        item { MentalSlider("Suicidal thoughts", check.suicidalThoughts) { check = check.copy(suicidalThoughts = it) } }
        item { MentalSlider("Appetite", check.appetite) { check = check.copy(appetite = it) } }
        item { MentalSlider("Social connection", check.connection) { check = check.copy(connection = it) } }
        item { MentalSlider("Sensory overload", check.sensoryOverload) { check = check.copy(sensoryOverload = it) } }
        item {
            OutlinedTextField(
                value = check.sleepHours.takeIf { it > 0 }?.toString() ?: "",
                onValueChange = { check = check.copy(sleepHours = it.toDoubleOrNull() ?: 0.0) },
                label = { Text("Sleep hours") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        }
        item {
            OutlinedTextField(check.notes, { check = check.copy(notes = it) }, label = { Text("What happened / what do you need to remember?") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        }
        if (check.selfHarmUrge >= 6 || check.suicidalThoughts >= 6) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Your log says things are intense right now.", fontWeight = FontWeight.Bold)
                        Text("Use your safety plan, contact someone you trust or your clinician. If you may act on these thoughts now, contact local emergency services or go somewhere you can be with another person.")
                    }
                }
            }
        }
        item {
            TextButton(onClick = { showHistory = !showHistory }) { Text(if (showHistory) "Hide recent check-ins" else "View recent check-ins") }
        }
        if (showHistory) items(store.mentalCheckIns.take(12)) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(15.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.dateTime.take(16).replace("T", "  "), fontWeight = FontWeight.SemiBold)
                    if (item.feelings.isNotEmpty()) Text(item.feelings.joinToString(" · ", transform=language::label), style = MaterialTheme.typography.bodyMedium)
                    if (item.detailedRatings) Text("Mood ${item.mood}/10 • Anxiety ${item.anxiety}/10 • Energy ${item.energy}/10", style = MaterialTheme.typography.bodySmall)
                    if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall)
                    if (item.selfHarmUrge > 0 || item.suicidalThoughts > 0) Text("Urges ${item.selfHarmUrge}/10 • Suicidal thoughts ${item.suicidalThoughts}/10", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
        Button(onClick = {
            store.addMentalCheckIn(check.copy(dateTime = LocalDateTime.now().toString()))
            saved = true
            check = MentalCheckIn(detailedRatings = false)
        }, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) { Text(if (saved) "Saved ✓" else "Save check-in") }
    }

    if (browseSymptoms) SymptomPicker("Sanctuary symptoms", mindTrackingGroups, check.feelings,
        previous = store.mentalCheckIns.flatMap { it.feelings }.toSet(),
        onChange = { check = check.copy(feelings = it); saved = false }, onClose = { browseSymptoms = false },
        recent = recentObservationLabels(store.mentalCheckIns.mapNotNull { row ->
            runCatching {java.time.LocalDate.parse(row.dateTime.take(10))}.getOrNull()?.let {it to row.feelings}
        },java.time.LocalDate.now()),catalog="sanctuary", pins=store.pinnedObservations("sanctuary"),
        onTogglePin={store.toggleObservationPin("sanctuary",it)})

}

@Composable
private fun MentalProfileTab(store: AppStore) {
    val stored = remember(store.mentalProfile) { runCatching { JSONObject(store.mentalProfile) }.getOrNull() }
    var diagnosed by rememberSaveable { mutableStateOf(stored?.optString("diagnosed") ?: "") }
    var exploring by rememberSaveable { mutableStateOf(stored?.optString("exploring") ?: "") }
    var notes by rememberSaveable { mutableStateOf(stored?.optString("notes") ?: store.mentalProfile) }
    var saved by remember { mutableStateOf(false) }
    var conditionTarget by rememberSaveable { mutableStateOf("") }
    var conditionSearch by rememberSaveable { mutableStateOf("") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("My mind, in my words", style = MaterialTheme.typography.headlineSmall)
            Text("You are more than a list of labels. Keep the context that helps you understand yourself.")
            BotanicalDivider()
        }
        item { OutlinedTextField(diagnosed, { diagnosed = it; saved = false }, label = { Text("Professionally diagnosed") }, supportingText = { Text("Conditions a qualified professional has diagnosed.") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(exploring, { exploring = it; saved = false }, label = { Text("Exploring or wondering about") }, supportingText = { Text("Questions to explore, kept separate from diagnoses.") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
        item {
            Text("Add a condition to your profile", style = MaterialTheme.typography.titleMedium)
            Text("Choose where it belongs. Browsing symptoms never adds a diagnosis.", style = MaterialTheme.typography.bodySmall)
            Row {
                TextButton(onClick = { conditionTarget = if (conditionTarget == "diagnosed") "" else "diagnosed" }) { Text("Diagnosed conditions") }
                TextButton(onClick = { conditionTarget = if (conditionTarget == "exploring") "" else "exploring" }) { Text("Exploring conditions") }
            }
            if (conditionTarget.isNotEmpty()) OutlinedTextField(conditionSearch, { conditionSearch = it }, label = { Text("Search conditions") }, modifier = Modifier.fillMaxWidth())
        }
        if (conditionTarget.isNotEmpty()) {
            items(conditionNames.filter { it.contains(conditionSearch.trim(), true) }) { name ->
                TextButton(onClick = {
                    if (conditionTarget == "diagnosed") {
                        if (diagnosed.lines().none { it.trim().equals(name, true) }) diagnosed = listOf(diagnosed.trim(), name).filter { it.isNotEmpty() }.joinToString("\n")
                    } else if (exploring.lines().none { it.trim().equals(name, true) }) exploring = listOf(exploring.trim(), name).filter { it.isNotEmpty() }.joinToString("\n")
                    saved = false
                }, modifier = Modifier.fillMaxWidth()) { Text("Add $name to $conditionTarget") }
            }
            item { Text("Not listed? Type any condition in the fields above. Keep your own wording."); TextButton(onClick = { conditionTarget = "" }) { Text("Close condition list") } }
        }
        item { OutlinedTextField(notes, { notes = it; saved = false }, label = { Text("My context & previous notes") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
        item { Button(onClick = { store.updateMentalProfile(JSONObject().put("diagnosed", diagnosed).put("exploring", exploring).put("notes", notes).toString()); saved = true }) { Text(if (saved) "Saved" else "Keep my profile") } }
        item { Text("Lilyly does not infer a diagnosis from your entries.", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun SafetyTab(store: AppStore) {
    var plan by remember(store.safetyPlan) { mutableStateOf(store.safetyPlan) }
    var incident by remember { mutableStateOf(IncidentLog()) }
    var reflect by rememberSaveable { mutableStateOf(false) }
    var history by rememberSaveable { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = .12f)), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("What helps me feel safe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Write this while things are relatively calm: warning signs, grounding steps, safe places, people to contact, clinician details, reasons to get through tonight, and what to put distance between you and when you are unsafe.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            OutlinedTextField(plan, { plan = it }, label = { Text("My people, places & grounding steps") }, modifier = Modifier.fillMaxWidth(), minLines = 9)
            Spacer(Modifier.height(8.dp))
            Button(onClick = { store.updateSafetyPlan(plan) }, modifier = Modifier.fillMaxWidth()) { Text("Keep my support plan") }
        }
        item {
            BotanicalDivider()
            TextButton(onClick = { reflect = !reflect }) { Text(if (reflect) "Close reflection" else "Reflect on a difficult moment") }
            Text("Only when you want to. Your support plan is here either way.", style = MaterialTheme.typography.bodySmall)
        }
        if (reflect) {
        item {
            Text("A difficult moment", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("For pattern recognition and care — never streaks, badges or injury rankings.", style = MaterialTheme.typography.bodySmall)
        }
        item {
            OutlinedTextField(incident.trigger, { incident = incident.copy(trigger = it) }, label = { Text("What happened before?") }, modifier = Modifier.fillMaxWidth())
        }
        item { MentalSlider("Urge before", incident.urgeBefore) { incident = incident.copy(urgeBefore = it) } }
        item {
            OutlinedTextField(incident.emotions, { incident = incident.copy(emotions = it) }, label = { Text("Emotions / state") }, modifier = Modifier.fillMaxWidth())
            CheckRowMental("An injury occurred", incident.injuryOccurred) { incident = incident.copy(injuryOccurred = it) }
            if (incident.injuryOccurred) {
                OutlinedTextField(incident.bodyArea, { incident = incident.copy(bodyArea = it) }, label = { Text("Body area") }, modifier = Modifier.fillMaxWidth())
                CheckRowMental("Medical attention may be needed", incident.medicalAttention) { incident = incident.copy(medicalAttention = it) }
                CheckRowMental("Medical care received", incident.medicalCareReceived) { incident = incident.copy(medicalCareReceived = it) }
            }
        }
        item {
            OutlinedTextField(incident.whatHelped, { incident = incident.copy(whatHelped = it) }, label = { Text("What helped afterward?") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(incident.contacted, { incident = incident.copy(contacted = it) }, label = { Text("Who did I contact?") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(incident.nextTime, { incident = incident.copy(nextTime = it) }, label = { Text("What might help next time?") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Button(onClick = { store.addIncident(incident.copy(dateTime = LocalDateTime.now().toString())); incident = IncidentLog() }, modifier = Modifier.fillMaxWidth()) { Text("Keep this reflection") }
        }
        }
        item { TextButton(onClick = { history = !history }) { Text(if (history) "Close past reflections" else "Open past reflections") } }
        if (history) {
        items(store.incidents.take(8)) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(15.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.dateTime.take(16).replace("T", "  "), fontWeight = FontWeight.SemiBold)
                    Text("Urge ${item.urgeBefore}/10${if (item.injuryOccurred) " • injury recorded" else ""}${if (item.medicalAttention) " • medical attention flagged" else ""}", style = MaterialTheme.typography.bodySmall)
                    if (item.trigger.isNotBlank()) Text("Before: ${item.trigger}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        }
        item { Spacer(Modifier.height(35.dp)) }
    }
}

@Composable
private fun MentalSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Text("$value / 10")
        }
        Slider(value = value.toFloat(), onValueChange = { onChange(it.roundToInt()) }, valueRange = 0f..10f, steps = 9)
    }
}

@Composable
private fun CheckRowMental(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.padding(top = 12.dp))
        Checkbox(checked, onChange)
    }
}
