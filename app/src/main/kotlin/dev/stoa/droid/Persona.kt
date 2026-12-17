package dev.stoa.droid

import androidx.compose.ui.graphics.Color
import dev.stoa.data.Philosopher

/** Who answers: one philosopher, or all three (D004-2). Colours are the mockup's avatar swatches. */
enum class Persona(
    val title: String,
    val initial: String,
    val subtitle: String,
    val blurb: String,
    val authors: Set<Philosopher>,
    /** Avatar background and initial colours; null uses the theme's primary container. */
    val swatch: Pair<Color, Color>?,
) {
    MARCUS(
        "Marcus Aurelius",
        "M",
        "Meditations",
        "Emperor, writing notes to himself. Meditations, 12 books.",
        setOf(Philosopher.MARCUS),
        Color(0xFFD9C3A0) to Color(0xFF3B2A10),
    ),
    EPICTETUS(
        "Epictetus",
        "E",
        "Enchiridion",
        "Freed slave turned teacher. Discourses and the Enchiridion.",
        setOf(Philosopher.EPICTETUS),
        Color(0xFFB9D2C4) to Color(0xFF173527),
    ),
    SENECA(
        "Seneca",
        "S",
        "Letters to Lucilius",
        "Statesman and playwright. 124 letters to his friend Lucilius.",
        setOf(Philosopher.SENECA),
        Color(0xFFE3B9B1) to Color(0xFF47201A),
    ),
    ALL(
        "The whole stoa",
        "Σ",
        "All three authors",
        "Search every text and let the best passages answer, whoever wrote them.",
        Philosopher.entries.toSet(),
        null,
    ),
    ;

    val hint get() = if (this == ALL) "Ask the Stoics…" else "Ask ${title.substringBefore(' ')}…"

    companion object {
        fun of(p: Philosopher) = entries.first { it.authors == setOf(p) }
    }
}
