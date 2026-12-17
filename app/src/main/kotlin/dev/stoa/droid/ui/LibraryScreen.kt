package dev.stoa.droid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.data.Passage
import dev.stoa.data.Philosopher
import dev.stoa.droid.Persona
import dev.stoa.droid.Work

@Composable
fun LibraryScreen(
    works: List<Work>,
    author: Philosopher?,
    query: String,
    results: List<Passage>,
    onFilter: (Philosopher?) -> Unit,
    onSearch: (String) -> Unit,
    onOpen: (Work, Passage?) -> Unit,
) {
    val shown = works.filter { author == null || it.philosopher == author }
    Column(Modifier.fillMaxSize()) {
        TopBar("Library")
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            item { SearchField(query, onSearch) }
            item { AuthorChips(author, onFilter) }
            when {
                query.isNotBlank() && results.isEmpty() ->
                    item { Muted("Nothing matched “$query”.", Modifier.padding(vertical = 16.dp)) }
                query.isNotBlank() ->
                    items(
                        results,
                        key = { it.id },
                    ) { p -> ResultRow(p) { onOpen(works.first { it.title == p.work }, p) } }
                else -> {
                    shown.firstOrNull()?.let { w -> item { ContinueCard(w) { onOpen(w, w.passages.first()) } } }
                    items(shown, key = { it.title }) { w -> WorkRow(w) { onOpen(w, null) } }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onSearch: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    TextField(
        value = query,
        onValueChange = onSearch,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp).testTag("search"),
        placeholder = { Text("Search the texts, e.g. “anger”") },
        leadingIcon = { Icon(StoaIcons.Search, null) },
        singleLine = true,
        shape = RoundedCornerShape(26.dp),
        colors =
            TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceContainer,
                unfocusedContainerColor = colors.surfaceContainer,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
    )
}

@Composable
private fun AuthorChips(
    author: Philosopher?,
    onFilter: (Philosopher?) -> Unit,
) {
    val options =
        listOf(null to "All") +
            listOf(Persona.MARCUS, Persona.EPICTETUS, Persona.SENECA).map {
                it.authors.single() to it.title.substringBefore(' ')
            }
    LazyRow(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(options) { (p, label) ->
            FilterChip(
                selected = author == p,
                onClick = { onFilter(p) },
                label = { Text(label) },
                modifier = Modifier.testTag("filter"),
                leadingIcon = if (author == p) ({ Icon(StoaIcons.Check, null, Modifier.size(16.dp)) }) else null,
            )
        }
    }
}

@Composable
private fun ContinueCard(
    work: Work,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val p = work.passages.first()
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.tertiaryContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text("Continue reading · ${p.ref}", fontSize = 12.sp, color = colors.onTertiaryContainer.copy(alpha = 0.8f))
        Text(
            "“${p.text}”",
            Modifier.padding(top = 4.dp),
            color = colors.onTertiaryContainer,
            fontFamily = Spectral,
            fontStyle = FontStyle.Italic,
            fontSize = 14.5.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WorkRow(
    work: Work,
    onClick: () -> Unit,
) {
    ListRow(onClick, Persona.of(work.philosopher)) {
        Text(work.title, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        Muted("${work.philosopher.displayName} · tr. ${work.translator}")
        Muted("${work.passages.size} passages")
    }
}

@Composable
private fun ResultRow(
    p: Passage,
    onClick: () -> Unit,
) {
    ListRow(onClick, Persona.of(p.philosopher)) {
        Text(p.ref, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        Text(p.text, fontFamily = Spectral, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ListRow(
    onClick: () -> Unit,
    persona: Persona,
    content: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(persona)
        Column(Modifier.weight(1f)) { content() }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun Muted(
    text: String,
    modifier: Modifier = Modifier,
) = Text(text, modifier, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
