package dev.stoa.droid.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Portico(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.primaryContainer),
        )
        Text("Stoa", Modifier.padding(top = 22.dp, bottom = 8.dp), fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Ask Marcus Aurelius, Epictetus and Seneca anything. They answer from their own words, and quote them.",
            color = colors.onSurfaceVariant,
            fontSize = 15.sp,
        )
        Row(
            Modifier
                .padding(vertical = 12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(StoaIcons.Lock, null, Modifier.size(16.dp), tint = colors.onSurfaceVariant)
            Text("Runs on this phone. Nothing leaves it.", color = colors.onSurfaceVariant, fontSize = 13.sp)
        }
        PageDots(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp))
        Button(onClick = onStart, Modifier.fillMaxWidth().heightIn(min = 44.dp)) { Text("Get started") }
    }
}

@Composable
private fun PageDots(modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(true, false, false).forEach { on ->
            Box(
                Modifier
                    .size(width = if (on) 22.dp else 8.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
            )
        }
    }
}

/** The mockup's hero: a portico at dawn, drawn from its 300×300 SVG, scaled to fill and anchored at the bottom. */
@Composable
private fun Portico(modifier: Modifier) {
    Canvas(modifier.semantics { contentDescription = "A Greek portico at dawn" }) {
        val s = maxOf(size.width / 300f, size.height / 300f)
        withTransform({
            translate((size.width - 300f * s) / 2f, size.height - 300f * s)
            scale(s, s, Offset.Zero)
        }) { drawPortico() }
    }
}

private fun path(d: String) = PathParser().parsePathString(d).toPath()

private val hill1 = path("M0 210 Q80 180 150 200 T300 190 V300 H0z")
private val hill2 = path("M0 236 Q90 214 170 232 T300 226 V300 H0z")
private val roof = path("M40 70 L150 26 L260 70 Z")
private val roofShade = path("M150 26 L260 70 H150z")

private fun DrawScope.box(
    color: Color,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
) = drawRect(color, Offset(x, y), Size(w, h))

private fun DrawScope.drawPortico() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6D9A8), Color(0xFFF2B98C)), 0f, 300f), size = Size(300f, 300f))
    drawCircle(Color(0xFFFFF3D6), 46f, Offset(210f, 150f))
    drawPath(hill1, Color(0xFF9FB8C6))
    drawPath(hill2, Color(0xFF2F5F7D))
    drawPath(roof, Color(0xFFF4EEE4))
    drawPath(roofShade, Color(0xFFDDD2C2))
    box(Color(0xFFE9E1D4), 34f, 70f, 232f, 14f)
    box(Color(0xFFC9BBA6), 34f, 84f, 232f, 4f)
    listOf(64f, 121f, 179f, 236f).forEach { x -> translate(x, 96f) { drawColumn() } }
    box(Color(0xFFEFE7DA), 26f, 254f, 248f, 10f)
    box(Color(0xFFE0D6C6), 18f, 264f, 264f, 40f)
    drawLine(Color.White.copy(alpha = 0.7f), Offset(18f, 264f), Offset(282f, 264f), 1.5f)
}

private val shaft =
    Brush.horizontalGradient(
        0f to Color(0xFFFBF7F0),
        0.6f to Color(0xFFE9E1D4),
        1f to Color(0xFFC9BBA6),
        startX = -11f,
        endX = 11f,
    )

private fun DrawScope.drawColumn() {
    drawRect(shaft, Offset(-11f, 0f), Size(22f, 150f))
    box(Color(0xFFF4EEE4), -15f, -8f, 30f, 9f)
    box(Color(0xFFD6CAB8), -15f, 150f, 30f, 8f)
    listOf(-4f, 4f).forEach { drawLine(Color(0xFFCBBFAE), Offset(it, 4f), Offset(it, 148f), 1.4f) }
}
