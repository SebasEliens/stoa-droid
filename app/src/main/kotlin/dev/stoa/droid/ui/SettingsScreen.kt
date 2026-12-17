package dev.stoa.droid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.droid.MockSettings

private val TONES = listOf("Terse", "Balanced", "Expansive")

/** Everything here but the model row, delete and "show welcome again" is mocked (D004-3). */
@Composable
fun SettingsScreen(
    settings: MockSettings,
    modelName: String?,
    onSettings: (MockSettings) -> Unit,
    onDeleteChats: () -> Unit,
    onReplayWelcome: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Settings")
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 0.dp)) {
            SectionLabel("Model", Modifier.padding(top = 0.dp))
            ModelRow(modelName)
            SectionLabel("Answers")
            AnswerKnobs(settings, onSettings)
            Storage()
            SectionLabel("Privacy")
            SwitchRow("Block network after setup", "Stoa works fully offline", settings.blockNetwork) {
                onSettings(settings.copy(blockNetwork = it))
            }
            ActionRow("Delete all conversations", MaterialTheme.colorScheme.error) { confirm = true }
            SectionLabel("Design preview")
            ActionRow("Show welcome and setup again", MaterialTheme.colorScheme.onSurface, onReplayWelcome)
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Delete all conversations?") },
            text = { Text("The chat on this phone is cleared. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    onDeleteChats()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ModelRow(modelName: String?) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(modelName ?: "No model on this phone")
            Text(
                if (modelName == null) "Demo answers: the best passage, no model" else "Runs on GPU via LiteRT-LM",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(StoaIcons.Chevron, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AnswerKnobs(
    settings: MockSettings,
    onSettings: (MockSettings) -> Unit,
) {
    Text("Tone")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        TONES.forEachIndexed { i, label ->
            SegmentedButton(
                selected = settings.tone == i,
                onClick = { onSettings(settings.copy(tone = i)) },
                shape = SegmentedButtonDefaults.itemShape(i, TONES.size),
            ) { Text(label) }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Passages per answer", Modifier.weight(1f))
        Text("${settings.passages}", fontWeight = FontWeight.Bold)
    }
    Slider(
        value = settings.passages.toFloat(),
        onValueChange = { onSettings(settings.copy(passages = it.toInt())) },
        valueRange = 1f..6f,
        steps = 4,
    )
    SwitchRow("Quote sources verbatim", "Show retrieved text under each answer", settings.verbatim) {
        onSettings(settings.copy(verbatim = it))
    }
}

/** Illustrative sizes from the mockup until model download exists. */
@Composable
private fun Storage() {
    val colors = MaterialTheme.colorScheme
    val parts =
        listOf(
            Triple("Language model", 550, colors.primary),
            Triple("Embedding model", 180, colors.tertiary),
            Triple("Texts and vector index", 62, Color(0xFF7FA7C0)),
            Triple("Conversations", 20, colors.outline),
        )
    SectionLabel("Storage · ${parts.sumOf { it.second }} MB (illustrative)")
    Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)), Arrangement.spacedBy(2.dp)) {
        parts.forEach { (_, mb, c) -> Box(Modifier.weight(mb.toFloat()).height(10.dp).background(c)) }
    }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        parts.forEach { (name, mb, c) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c))
                Text(name, Modifier.weight(1f), fontSize = 12.5.sp, color = colors.onSurfaceVariant)
                Text("$mb MB", fontSize = 12.5.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ActionRow(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 14.dp),
        color = color,
    )
}
