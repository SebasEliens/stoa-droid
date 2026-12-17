package dev.stoa.droid.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.data.Philosopher
import dev.stoa.droid.Persona

@Composable
fun PickerScreen(
    current: Persona,
    counts: Map<Philosopher, Int>,
    onPick: (Persona) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Who will you ask?", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Persona.entries.forEach { p ->
                PersonaCard(p, p == current, p.authors.sumOf { counts[it] ?: 0 }) { onPick(p) }
            }
        }
    }
}

@Composable
private fun PersonaCard(
    persona: Persona,
    selected: Boolean,
    passages: Int,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .testTag("persona")
            .selectable(selected, onClick = onClick, role = Role.RadioButton),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(1.dp, colors.primary) else null,
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(persona, 52.dp)
            Column(Modifier.weight(1f)) {
                Text(persona.title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                val sub = if (selected) colors.onPrimaryContainer.copy(alpha = 0.8f) else colors.onSurfaceVariant
                Text(persona.blurb, fontSize = 13.sp, lineHeight = 17.sp, color = sub)
                Text("$passages passages", fontSize = 13.sp, color = sub)
            }
            Icon(StoaIcons.Check, null, Modifier.alpha(if (selected) 1f else 0f), tint = colors.primary)
        }
    }
}
