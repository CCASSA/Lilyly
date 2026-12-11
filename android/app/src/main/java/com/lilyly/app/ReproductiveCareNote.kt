package com.lilyly.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

private val movementOrFluid = setOf("Baby moving less than usual","Baby's usual movement pattern changed",
    "No baby movements when usually felt","Watery fluid leaking in pregnancy","Sudden gush of fluid in pregnancy",
    "Vaginal bleeding in pregnancy","Itchy palms or soles")
private val emergencies = setOf("Passed out","New chest pain or pressure","Sudden difficulty breathing",
    "Heavy vaginal bleeding during pregnancy","Heavy bleeding after birth","Sudden severe pelvic pain",
    "Coughing up blood","Thoughts of harming myself or my baby","New confusion after birth",
    "Hearing or seeing things others don't after birth","One-sided painful or swollen leg")
private val maternalWarnings = setOf("Severe or persistent headache","Sudden blurred vision or flashing lights",
    "Fever of 38°C or higher","Sudden swelling of face or hands","Severe or persistent abdominal pain",
    "Foul-smelling discharge after birth","Cannot keep fluids down")
private val ectopicSymptoms = setOf("Pelvic pain on one side","Shoulder-tip pain","Spotting","Vaginal bleeding in pregnancy","Passing tissue vaginally")
private val followUpSigns = setOf("Bleeding after menopause","Breast or chest lump","Armpit lump","Bloody nipple discharge",
    "Vulval sore that won't heal","New vulval lump")
internal fun reproductiveCareMessages(selected: Set<String>, pregnancyContext: Boolean): List<String> = buildList {
    if(selected.any {it in emergencies}) add("If this is happening now, seek urgent medical help. If you may be in immediate danger, call your local emergency number. Don't wait to finish logging.")
    if(selected.any {it in movementOrFluid}) add("If you’re pregnant and this is happening now, contact your maternity team or urgent care now. Don’t wait for another movement, another check, or a log entry.")
    if(selected.any {it in maternalWarnings}) add("If you’re pregnant or gave birth in the past year and this is happening now, seek medical help right away. Tell them about the pregnancy or birth.")
    if(selected.any {it in ectopicSymptoms && (pregnancyContext || it!="Spotting")}) add("If pregnancy is possible and you have bleeding, one-sided pelvic pain or pain at the tip of your shoulder, seek urgent medical advice, even without a positive test.")
    if(selected.any {it in followUpSigns})add("Arrange a medical check for a new unexplained change like this. Bleeding after menopause should be checked even if it happens only once.")
}

@Composable
internal fun ReproductiveCareNote(selected: Set<String>, pregnancyContext: Boolean) {
    reproductiveCareMessages(selected,pregnancyContext).forEach {message ->
        Text(message,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
    }
}

/** Reveals existing guidance immediately without changing when it applies or how records are saved. */
@Composable
internal fun ReproductiveCareDialog(messages: List<String>, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(dismissOnClickOutside = false),
        modifier = Modifier.testTag("reproductive-care-dialog"),
        title = { Text("Care guidance", Modifier.semantics { heading() }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                messages.forEach { message ->
                    Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Back to checklist") } }
    )
}
