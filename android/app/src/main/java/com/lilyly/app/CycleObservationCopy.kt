package com.lilyly.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun cycleObservationCopy(
    label: String, visits: List<RecordedObservation>, today: LocalDate, days: Int?, includeRatings: Boolean
): String {
    val first = days?.takeIf { it > 0 }?.let { today.minusDays(it.toLong() - 1) }
    val recorded = visits.filter { it.date <= today && (first == null || it.date >= first) }
        .distinctBy { it.date }.sortedByDescending { it.date }
    require(recorded.isNotEmpty())
    return buildString {
        appendLine("Lilyly — recorded symptom dates")
        appendLine("Symptom: ${label.replace(Regex("[\\p{Cc}\\p{Zl}\\p{Zp}]"), " ").trim()}")
        appendLine(first?.let { "Date range: $it through $today (inclusive)" } ?: "Date range: all recorded dates through $today")
        appendLine("Only dates this symptom was logged. An unlisted date does not mean it was absent.")
        appendLine()
        recorded.forEach { visit ->
            append(visit.date)
            if (includeRatings) append(" · ${visit.intensity?.label ?: "Not rated"}")
            appendLine()
        }
    }
}

@Composable
internal fun CycleObservationCopyButton(
    label: String, visits: List<RecordedObservation>, today: LocalDate, days: Int?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var show by remember { mutableStateOf(false) }
    var includeRatings by remember { mutableStateOf(false) }
    // Deliberately not saved across process recreation, and never written to a temporary local file.
    var pendingCopy by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val copy = pendingCopy
        pendingCopy = null
        if (uri != null && copy == null) {
            status = "No report was written. Please review the copy again."
        } else if (uri != null && copy != null) {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)
                            ?.use { it.write(copy) } ?: error("Open failed")
                    }
                    status = "Symptom dates copy saved."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    status = "Couldn’t save the copy. Check the destination for an incomplete file."
                } finally {
                    busy = false
                }
            }
        }
    }
    TextButton(enabled = visits.isNotEmpty() && !busy && pendingCopy == null, onClick = {
        includeRatings = false
        status = ""
        show = true
    }) { Text("Export these dates") }
    if (status.isNotBlank()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall)
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text("Export one symptom?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val noun = if (visits.size == 1) "date" else "dates"
                val range = days?.let { "from the last $it days" } ?: "from all dates"
                Text("Export ${visits.size} recorded $noun $range for $label. Other symptoms, notes and pregnancy notebook entries are not included.")
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                        value = includeRatings, role = Role.Checkbox, onValueChange = { includeRatings = it }
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Checkbox(checked = includeRatings, onCheckedChange = null)
                    Text("Include intensity ratings")
                }
                Text("The text file isn’t encrypted or protected by Lilyly’s app lock. Choose where it goes. A cloud folder may sync it outside this device.")
            }
        },
        confirmButton = {
            TextButton(enabled = visits.isNotEmpty(), onClick = {
                val copy = cycleObservationCopy(label, visits, today, days, includeRatings)
                pendingCopy = copy
                show = false
                try {
                    picker.launch("Lilyly-recorded-dates.txt")
                } catch (_: Exception) {
                    pendingCopy = null
                    status = "Couldn’t open the file picker. No copy was written."
                }
            }) { Text("Choose file location") }
        },
        dismissButton = { TextButton(onClick = { show = false }) { Text("Cancel export") } }
    )
}
