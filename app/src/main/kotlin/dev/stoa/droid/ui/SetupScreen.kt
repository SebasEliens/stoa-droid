package dev.stoa.droid.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.droid.MockSettings

val MODELS =
    listOf(
        "Gemma 3 1B" to "About 550 MB. Fast, good for short answers. Recommended for this phone.",
        "Gemma 3n E2B" to "About 3 GB. Richer answers, slower, warmer battery.",
    )

/** Mocked first-run download (D004-3): progress is simulated on the frame clock; nothing touches the network. */
@Composable
fun SetupScreen(
    settings: MockSettings,
    passageCount: Int,
    onSettings: (MockSettings) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    var running by rememberSaveable { mutableStateOf(false) }
    var elapsed by rememberSaveable { mutableFloatStateOf(0f) }
    val done = elapsed >= SIM_MS
    LaunchedEffect(running) {
        var last = withFrameMillis { it }
        while (running && elapsed < SIM_MS) {
            val now = withFrameMillis { it }
            elapsed = (elapsed + (now - last)).coerceAtMost(SIM_MS)
            last = now
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar("Set up the stoa", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionLabel("Choose a language model", Modifier.padding(top = 0.dp))
            MODELS.forEachIndexed { i, (name, about) ->
                ModelCard(name, about, settings.model == i) { onSettings(settings.copy(model = i)) }
            }
            SwitchRow("Download on Wi-Fi only", "The only time Stoa uses the network", settings.wifiOnly) {
                onSettings(settings.copy(wifiOnly = it))
            }
            SectionLabel("Progress")
            Step("Texts bundled", "3 authors, $passageCount passages", 1f)
            Step("Embedding model", null, phase(elapsed, 0f, 1_200f))
            Step(MODELS[settings.model].first, null, phase(elapsed, 1_200f, 4_200f))
            Step("Build search index", if (elapsed < 4_200f) "waiting" else null, phase(elapsed, 4_200f, SIM_MS))
            Button(
                onClick = { if (done) onDone() else running = !running },
                Modifier.fillMaxWidth().padding(vertical = 12.dp).heightIn(min = 44.dp),
            ) {
                Text(
                    if (done) {
                        "Start talking"
                    } else if (running) {
                        "Pause"
                    } else {
                        "Download and set up"
                    },
                )
            }
        }
    }
}

private const val SIM_MS = 5_800f

private fun phase(
    t: Float,
    from: Float,
    to: Float,
) = ((t - from) / (to - from)).coerceIn(0f, 1f)

@Composable
private fun ModelCard(
    name: String,
    about: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .selectable(selected, onClick = onClick, role = Role.RadioButton),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
    ) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.Top) {
            RadioButton(selected = selected, onClick = null, Modifier.padding(12.dp))
            Column(Modifier.padding(top = 8.dp, bottom = 8.dp, end = 8.dp)) {
                Text(name, fontWeight = FontWeight.Bold)
                Text(about, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Step(
    name: String,
    note: String?,
    progress: Float,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                if (progress >= 1f) StoaIcons.Check else StoaIcons.Down,
                null,
                Modifier.size(16.dp),
                tint = if (progress >= 1f) colors.primary else colors.onSurfaceVariant,
            )
            Text(name, Modifier.weight(1f))
            Text(
                note ?: if (progress >= 1f) "done" else "${(progress * 100).toInt()}%",
                fontSize = 12.5.sp,
                color = colors.onSurfaceVariant,
            )
        }
        if (note == null || progress < 1f) {
            LinearProgressIndicator(progress = { progress }, Modifier.fillMaxWidth().padding(start = 26.dp))
        }
    }
}
