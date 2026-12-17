package dev.stoa.droid.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The whole retrieved passage, verbatim from the corpus, with its rank (D004-5). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceSheet(
    cited: Cited,
    onDismiss: () -> Unit,
    onReadInContext: () -> Unit,
) {
    val p = cited.passage
    // Fully expanded: half-open, the buttons under a long passage would sit below the screen edge.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 22.dp)) {
            Text(p.ref, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Text(
                "Rank ${cited.rank} of ${cited.of} · verbatim · tr. ${p.translator}",
                Modifier.padding(top = 2.dp, bottom = 12.dp),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // A long passage scrolls inside the sheet so the buttons below it stay on screen.
            Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                QuoteBlock(p.text, cite = null, Modifier.testTag("sheet-passage"), large = true)
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onDismiss, Modifier.weight(1f).heightIn(min = 44.dp)) { Text("Close") }
                Button(onClick = onReadInContext, Modifier.weight(1f).heightIn(min = 44.dp)) { Text("Read in context") }
            }
        }
    }
}
