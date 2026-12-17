package dev.stoa.droid.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.data.Passage
import dev.stoa.droid.Persona
import dev.stoa.droid.Turn
import dev.stoa.rag.Answer
import dev.stoa.rag.Block

@Composable
fun ChatScreen(
    persona: Persona,
    turns: List<Turn>,
    busy: Boolean,
    modelLabel: String,
    onAsk: (String) -> Unit,
    onPick: () -> Unit,
    onNewChat: () -> Unit,
    onReadInContext: (Passage) -> Unit,
) {
    var cited by remember { mutableStateOf<Cited?>(null) }
    val list = rememberLazyListState()
    LaunchedEffect(turns.size) { if (turns.isNotEmpty()) list.animateScrollToItem(turns.lastIndex) }
    Column(Modifier.fillMaxSize()) {
        ChatBar(persona, onPick, onNewChat)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding =
                androidx.compose.foundation.layout
                    .PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (turns.isEmpty()) item { EmptyChat(persona) }
            items(turns) { TurnView(it, modelLabel) { c -> cited = c } }
        }
        Composer(persona.hint, busy, onAsk)
    }
    cited?.let { c ->
        SourceSheet(c, onDismiss = { cited = null }) {
            cited = null
            onReadInContext(c.passage)
        }
    }
}

/** A tapped source: the passage and its rank among the answer's retrieved passages (D004-5). */
data class Cited(
    val passage: Passage,
    val rank: Int,
    val of: Int,
)

@Composable
private fun ChatBar(
    persona: Persona,
    onPick: () -> Unit,
    onNewChat: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "Choose who answers", role = Role.Button, onClick = onPick)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Avatar(persona)
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(persona.title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Icon(StoaIcons.Down, null, Modifier.size(16.dp))
                }
                Text(
                    "${persona.subtitle} · on device",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Box {
            IconButton(onClick = { menu = true }) { Icon(StoaIcons.More, "More") }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("New conversation") }, onClick = {
                    menu = false
                    onNewChat()
                })
            }
        }
    }
}

@Composable
private fun EmptyChat(persona: Persona) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(persona, 64.dp)
        Text(
            "Ask anything. Answers quote the texts, word for word.",
            Modifier.padding(top = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TurnView(
    turn: Turn,
    modelLabel: String,
    onCite: (Cited) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            turn.question,
            Modifier
                .align(Alignment.End)
                .padding(vertical = 8.dp)
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                .background(colors.primary)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            color = colors.onPrimary,
        )
        val answer = turn.answer
        if (answer == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp))
        } else {
            AnswerView(answer, modelLabel, onCite)
        }
    }
}

@Composable
private fun AnswerView(
    answer: Answer,
    modelLabel: String,
    onCite: (Cited) -> Unit,
) {
    answer.blocks.forEach { block ->
        when (block) {
            is Block.Prose -> Text(block.text, Modifier.padding(bottom = 10.dp), fontSize = 15.sp, lineHeight = 22.sp)
            is Block.Quote -> {
                val p = block.passage
                QuoteBlock(
                    block.text,
                    "${p.philosopher.displayName}, ${p.ref} · tr. ${p.translator}",
                    Modifier.padding(bottom = 10.dp),
                )
            }
        }
    }
    if (answer.sources.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            answer.sources.forEachIndexed { i, p ->
                SourceChip(i + 1, p.ref) { onCite(Cited(p, i + 1, answer.sources.size)) }
            }
        }
    }
    Row(
        Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(StoaIcons.Lock, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "$modelLabel · ${answer.sources.size} passages",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourceChip(
    n: Int,
    ref: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.testTag("source").semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, colors.outlineVariant),
        color = colors.surface,
        contentColor = colors.onSurfaceVariant,
    ) {
        Row(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "$n",
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.tertiaryContainer)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                color = colors.onTertiaryContainer,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(ref, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun Composer(
    hint: String,
    busy: Boolean,
    onAsk: (String) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text(hint) },
            shape = RoundedCornerShape(24.dp),
            maxLines = 4,
            colors =
                TextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainer,
                    unfocusedContainerColor = colors.surfaceContainer,
                    focusedIndicatorColor = colors.surfaceContainer.copy(alpha = 0f),
                    unfocusedIndicatorColor = colors.surfaceContainer.copy(alpha = 0f),
                ),
        )
        FilledIconButton(
            onClick = {
                onAsk(input)
                input = ""
            },
            enabled = !busy && input.isNotBlank(),
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(16.dp),
            colors =
                IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ),
        ) { Icon(StoaIcons.Send, "Send") }
    }
}
