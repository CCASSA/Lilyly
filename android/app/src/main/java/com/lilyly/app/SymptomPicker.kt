package com.lilyly.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Separate full-screen browser keeps both daily forms short and the Done action visible.
 * Changes belong to the parent's saveable draft; Done never silently saves a health record. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SymptomPicker(
    title: String, groups: List<TrackingGroup>, selected: Set<String>, previous: Set<String> = emptySet(),
    onChange: (Set<String>) -> Unit, onClose: () -> Unit,
    showReproductiveCare: Boolean = false, pregnancyContext: Boolean = false,
    recent: List<String> = emptyList(), catalog: String = "",
    pins: List<String> = emptyList(), onTogglePin: ((String) -> Unit)? = null
) {
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf("") }
    var collapsedSearchGroups by rememberSaveable(query) { mutableStateOf(emptyList<String>()) }
    var tab by rememberSaveable { mutableStateOf("browse") }
    var custom by rememberSaveable { mutableStateOf("") }
    var showCustom by rememberSaveable { mutableStateOf(false) }
    var sourceError by remember { mutableStateOf(false) }
    var showCareGuidance by rememberSaveable { mutableStateOf(false) }
    var newlyTriggeredCare by remember { mutableStateOf(emptyList<String>()) }
    val careMessages = if(showReproductiveCare) reproductiveCareMessages(selected,pregnancyContext) else emptyList()
    val uri = LocalUriHandler.current
    val language=observationLanguage()
    val known = remember(groups) { groups.flatMap { it.choices }.toSet() }
    val personal = (previous + selected + pins).filterNot { it in known }.sorted()
    val allGroups = if (personal.isEmpty()) groups else listOf(TrackingGroup("personal", "Your own observations", "Your saved custom labels and earlier observations.", personal)) + groups
    val matches = remember(allGroups, query, catalog, language) { matchingTrackingGroups(allGroups, query, catalog, language) }
    val ambiguousLabels=remember(language,known,personal) {
        if(language.labels.isEmpty()) emptySet()
        else (known+personal).groupBy {observationSearchKey(language.label(it))}
            .filterValues {it.size>1}.values.flatten().toSet()
    }
    fun visible(value:String):String {
        val label=language.label(value)
        return if(value in ambiguousLabels && label!=value) "$label ($value)" else label
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal = 16.dp)) {
                val focus = LocalFocusManager.current
                fun changeSelection(next: Set<String>) {
                    if (showReproductiveCare) {
                        val newlyTriggered = reproductiveCareMessages(next,pregnancyContext).filterNot { it in careMessages }
                        if (newlyTriggered.isNotEmpty()) {
                            focus.clearFocus()
                            newlyTriggeredCare = newlyTriggered
                            showCareGuidance = true
                        }
                    }
                    onChange(next)
                }
                fun toggle(value: String) { changeSelection(if (value in selected) selected - value else selected + value) }
                fun submitObservation() {
                    val label = custom.trim()
                    if (label.isEmpty()) return
                    changeSelection(selected + label)
                    focus.clearFocus()
                    custom = ""
                    showCustom = false
                }
                val listState = rememberLazyListState()
                val activeQuery = query.trim()
                LaunchedEffect(tab, activeQuery) { listState.scrollToItem(0) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close symptom browser") }
                }
                OutlinedTextField(query, { query = it }, label = { Text("Search symptoms or groups") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear symptom search") } })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(tab=="browse", { tab = "browse" }, label = { Text("Browse groups") })
                    if(recent.isNotEmpty() || tab=="recent") FilterChip(tab=="recent", {
                        focus.clearFocus()
                        tab="recent"
                        query=""
                    }, label = { Text("Recently logged") })
                    if(pins.isNotEmpty() || tab=="pinned") FilterChip(tab=="pinned", {
                        focus.clearFocus()
                        tab="pinned"
                        query=""
                    }, label = { Text("Pinned") })
                    FilterChip(tab=="selected", {
                        focus.clearFocus()
                        tab = "selected"
                        query = ""
                    }, label = { Text("Selected (${selected.size})") })
                }
                LazyColumn(Modifier.weight(1f).testTag("symptom-browser"), state = listState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if(showReproductiveCare && activeQuery.isEmpty() && tab=="browse") item("reproductive-intro") {
                        Text("Any group is available whether or not you bleed, are pregnant, have a uterus, or have a diagnosis. Search or add your own words.",style=MaterialTheme.typography.bodySmall)
                    }
                    if (tab!="browse") {
                        val filteringRecent=tab=="recent"
                        val filteringPins=tab=="pinned"
                        val values=(when {
                            filteringRecent -> recent
                            filteringPins -> pins
                            else -> selected.sorted()
                        }).filter { language.matches(it,query) }
                        if(filteringRecent) item("recent-note") {
                            Text("From your own nearby saved logs (up to 30 days back). Nothing is added unless you select it.",style=MaterialTheme.typography.bodySmall)
                        }
                        if(filteringPins) item("pinned-note") {
                            Text("Pinned shortcuts stay here until you unpin them. Pinning never adds an observation to your log.",style=MaterialTheme.typography.bodySmall)
                            if(pins.size >= maxObservationPins) Text("Shortcut list full. Unpin something before adding more.",style=MaterialTheme.typography.bodySmall)
                        }
                        if (values.isEmpty()) item {
                            Text(when {
                                filteringRecent -> "No recently logged observations match."
                                filteringPins && pins.isEmpty() -> "No pinned observations yet. Use the bookmark beside an observation."
                                filteringPins -> "No pinned observations match this search."
                                selected.isEmpty() -> "Nothing selected yet. Open a group or search to begin."
                                else -> "No selected observations match this search."
                            })
                        }
                        items(values, key = { "$tab:$it" }) { value -> PinnedSymptomRow(value, visible(value), value in selected, pins, onTogglePin) { toggle(value) } }
                    } else {
                        if (matches.isEmpty()) item { Text("No matching observations. Try another word or add your own below.") }
                        matches.forEach { group ->
                            val open = if (query.isNotBlank()) group.id !in collapsedSearchGroups else expanded == group.id
                            item(key = "group:${group.id}") {
                                TextButton(onClick = { if (query.isNotBlank()) collapsedSearchGroups = if (group.id in collapsedSearchGroups) collapsedSearchGroups - group.id else collapsedSearchGroups + group.id else expanded = if (expanded == group.id) "" else group.id }, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                                        Text(language.title(catalog,group), style = MaterialTheme.typography.titleMedium)
                                        Text("${group.choices.count { it in selected }} selected · ${group.choices.size} options", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, if (open) "Collapse group" else "Expand group")
                                }
                            }
                            if (open) {
                                item(key = "note:${group.id}") {
                                    Text(group.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (group.source.isNotBlank()) TextButton(onClick = { sourceError = runCatching { uri.openUri(group.source) }.isFailure }) { Text("Read source · opens browser") }
                                }
                                items(group.choices, key = { "${group.id}:$it" }) { value -> PinnedSymptomRow(value, visible(value), value in selected, pins, onTogglePin) { toggle(value) } }
                            }
                            item(key = "divider:${group.id}") { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .35f)) }
                        }
                    }
                    item("custom-toggle") {
                        TextButton(onClick = { if (showCustom) focus.clearFocus(); showCustom = !showCustom }) {
                            Text(if (showCustom) "Close custom observation" else "Add your own observation")
                        }
                    }
                    if (showCustom) {
                        item("custom-field") {
                            OutlinedTextField(custom, { custom = it.take(80) }, label = { Text("Custom observation") },
                                modifier = Modifier.fillMaxWidth(), singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitObservation() }),
                                trailingIcon = {
                                    IconButton(enabled=custom.isNotBlank(),onClick={submitObservation()},
                                        modifier=Modifier.testTag("save-custom-observation")) {
                                        Icon(Icons.Default.Add,contentDescription="Add to this log")
                                    }
                                })
                        }
                    }
                    item("observation-note") {
                        if (sourceError) Text("Could not open the source. A browser is needed to view it.")
                        Text("Groups help you find words; they do not diagnose you or assign a cause. Overlapping observations are saved once. Unchecked does not mean absent.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if(careMessages.isNotEmpty()) {
                    TextButton(onClick = {
                        focus.clearFocus()
                        newlyTriggeredCare = emptyList()
                        showCareGuidance = true
                    }, modifier = Modifier.fillMaxWidth()) { Text("View care guidance") }
                }
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text("Done · ${selected.size} selected") }
                Text("Return to your log, then tap Save to keep your changes.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
    }
    if(showCareGuidance && careMessages.isNotEmpty()) {
        val messages = newlyTriggeredCare.filter { it in careMessages }.ifEmpty { careMessages }
        ReproductiveCareDialog(messages) {
            showCareGuidance = false
            newlyTriggeredCare = emptyList()
        }
    }
}

@Composable
private fun PinnedSymptomRow(
    canonical: String, label: String, selected: Boolean, pins: List<String>,
    togglePin: ((String) -> Unit)?, toggle: () -> Unit
) {
    val pinned = canonical in pins
    SymptomCheckRow(label, selected, toggle, togglePin?.let { pin -> { pin(canonical) } },
        pinned, validObservationPin(canonical) && (pinned || pins.size < maxObservationPins))
}

@Composable
private fun SymptomCheckRow(
    label: String, checked: Boolean, onToggle: () -> Unit,
    onPin: (() -> Unit)?, pinned: Boolean, pinEnabled: Boolean
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                .padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = null)
            Text(label, modifier = Modifier.weight(1f).padding(start = 8.dp), style = MaterialTheme.typography.bodyLarge)
        }
        if (onPin != null) IconButton(enabled = pinEnabled, onClick = onPin) {
            Icon(if (pinned) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = if (pinned) "Unpin $label" else "Pin $label")
        }
    }
}

@Composable
internal fun ObservationCareNote(selected: Set<String>) {
    if (selected.any { it in setOf("Self-harm urges", "Suicidal thoughts", "Thoughts about death") }) {
        Text("If these thoughts feel hard to manage, reach out to someone you trust or your clinician. If you might act on them now, seek local emergency help or go somewhere you can be with another person.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    if (selected.any { it in setOf("Blood in urine", "Blood in stool", "Bleeding after sex", "Bleeding between periods", "Changing protection every 1–2 hours", "Clots larger than 2.5 cm") }) {
        Text("Arrange medical advice for unusual or heavy bleeding. Severe pelvic pain with faintness, breathing difficulty or heavy bleeding needs urgent help; do not assume it is your period.", style = MaterialTheme.typography.bodySmall)
    }
}
