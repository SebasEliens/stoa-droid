package dev.stoa.droid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.droid.Work

/** A work read straight through; "Read in context" opens it at [focusId], highlighted. */
@Composable
fun ReaderScreen(
    work: Work,
    focusId: String?,
    onBack: () -> Unit,
) {
    val focus = work.passages.indexOfFirst { it.id == focusId }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = focus.coerceAtLeast(0))
    LaunchedEffect(focus) { if (focus >= 0) list.scrollToItem(focus) }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().testTag("reader")) {
        TopBar(work.title, onBack = onBack)
        LazyColumn(state = list, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            itemsIndexed(work.passages, key = { _, p -> p.id }) { i, p ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (i == focus) colors.tertiaryContainer else Color.Transparent)
                        .padding(12.dp),
                ) {
                    Text(p.ref, color = colors.tertiary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(
                        p.text,
                        Modifier.padding(top = 4.dp),
                        fontFamily = Spectral,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                    )
                }
            }
            item {
                Text(
                    "Translated by ${work.translator}. Public domain.",
                    Modifier.padding(vertical = 16.dp),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
