package dev.stoa.droid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.stoa.droid.Persona

/** The mockup's 56 dp top bar: an optional back arrow, a title, and trailing actions. */
@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(StoaIcons.Back, contentDescription = "Back") }
        }
        Text(
            title,
            Modifier.weight(1f).padding(start = 8.dp),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
        )
        actions()
    }
}

@Composable
fun Avatar(
    persona: Persona,
    size: Dp = 36.dp,
) {
    val (bg, fg) =
        persona.swatch
            ?: (MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer)
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(
            persona.initial,
            color = fg,
            fontFamily = Spectral,
            fontWeight = FontWeight.Medium,
            fontSize = (size.value * 0.42f).sp,
        )
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text,
    modifier.padding(top = 16.dp, bottom = 6.dp),
    color = MaterialTheme.colorScheme.primary,
    fontSize = 13.sp,
    fontWeight = FontWeight.SemiBold,
)

/** Test tags of a quote's verbatim text and its source line (the device journey checks them). */
const val QUOTE_TEXT = "quote-text"
const val QUOTE_CITE = "quote-cite"

/** Verbatim corpus text: serif italic with a bronze rule and source line. Never model output. */
@Composable
fun QuoteBlock(
    text: String,
    cite: String?,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(if (large) colors.surfaceContainer else colors.surfaceContainerLow),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(colors.tertiary))
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text,
                Modifier.testTag(QUOTE_TEXT),
                fontFamily = Spectral,
                fontStyle = FontStyle.Italic,
                fontSize = if (large) 16.sp else 15.sp,
                lineHeight = if (large) 23.sp else 22.sp,
            )
            if (cite != null) {
                Text(
                    cite,
                    Modifier.testTag(QUOTE_CITE),
                    color = colors.tertiary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (subtitle != null) {
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.5.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
