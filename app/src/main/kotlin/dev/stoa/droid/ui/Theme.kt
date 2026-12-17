package dev.stoa.droid.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import dev.stoa.droid.R

/** Spectral is for verbatim Stoic text only; the UI uses the system sans (the mockup's rule). */
val Spectral =
    FontFamily(
        Font(R.font.spectral_regular),
        Font(R.font.spectral_italic, style = FontStyle.Italic),
        Font(R.font.spectral_medium, FontWeight.Medium),
    )

// The mockup's M3 tonal scheme: Aegean blue primary, bronze tertiary for citations.
private val Light =
    lightColorScheme(
        primary = Color(0xFF2F5F7D),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFC8E6FF),
        onPrimaryContainer = Color(0xFF001E30),
        secondaryContainer = Color(0xFFD6E4F0),
        onSecondaryContainer = Color(0xFF0F1D28),
        tertiary = Color(0xFF7A5A1E),
        tertiaryContainer = Color(0xFFFFDEA6),
        onTertiaryContainer = Color(0xFF271900),
        background = Color(0xFFF7F9FC),
        onBackground = Color(0xFF171C20),
        surface = Color(0xFFF7F9FC),
        onSurface = Color(0xFF171C20),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF0F3F7),
        surfaceContainer = Color(0xFFE8ECF1),
        surfaceContainerHigh = Color(0xFFE3E8EE),
        surfaceContainerHighest = Color(0xFFDFE4EA),
        onSurfaceVariant = Color(0xFF41484E),
        outline = Color(0xFF72787E),
        outlineVariant = Color(0xFFC1C7CE),
        error = Color(0xFFBA1A1A),
    )

private val Dark =
    darkColorScheme(
        primary = Color(0xFF9ACBEC),
        onPrimary = Color(0xFF003350),
        primaryContainer = Color(0xFF0F4A67),
        onPrimaryContainer = Color(0xFFC8E6FF),
        secondaryContainer = Color(0xFF2C3D4A),
        onSecondaryContainer = Color(0xFFD6E4F0),
        tertiary = Color(0xFFE8C17A),
        tertiaryContainer = Color(0xFF5D4204),
        onTertiaryContainer = Color(0xFFFFDEA6),
        background = Color(0xFF101417),
        onBackground = Color(0xFFDFE3E8),
        surface = Color(0xFF101417),
        onSurface = Color(0xFFDFE3E8),
        surfaceContainerLowest = Color(0xFF0C151B),
        surfaceContainerLow = Color(0xFF171C20),
        surfaceContainer = Color(0xFF1E2429),
        surfaceContainerHigh = Color(0xFF232A2F),
        surfaceContainerHighest = Color(0xFF283036),
        onSurfaceVariant = Color(0xFFC0C7CE),
        outline = Color(0xFF8A9198),
        outlineVariant = Color(0xFF41484E),
        error = Color(0xFFFFB4AB),
    )

@Composable
fun StoaTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
