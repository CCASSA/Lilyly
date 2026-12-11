package com.lilyly.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Only lock copy is composed here; the caller independently guards private navigation. */
@Composable
internal fun LilylyLockScreen(authMessage: String, onUnlock: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                Modifier.fillMaxSize().testTag("lilyly-locked-screen").verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("☾", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.displayLarge)
                Text("Your world, kept private", Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("Unlock with Android biometrics or your phone’s screen lock.", textAlign = TextAlign.Center)
                Button(onClick = onUnlock, modifier = Modifier.fillMaxWidth()) { Text("Open Lilyly") }
                if (authMessage.isNotBlank()) Text(
                    authMessage, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, textAlign = TextAlign.Center
                )
            }
        }
    }
}
