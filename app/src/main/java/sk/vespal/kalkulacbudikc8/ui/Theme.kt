package sk.vespal.kalkulacbudikc8.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Farby z grafického návrhu. */
object C {
    val Bg = Color(0xFFF7F5F2)
    val Surface = Color(0xFFFFFFFF)
    val KeyGray = Color(0xFFECE9E4)
    val Track = Color(0xFFE2DFDA)
    val OpBg = Color(0xFFE3E6F3)
    val Indigo = Color(0xFF2B2F6B)
    val IndigoLight = Color(0xFF5E64B8)
    val Accent = Color(0xFFFF5A2E)
    val AccentDark = Color(0xFFC2410C)
    val AccentSoft = Color(0xFFFFE4DA)
    val BackKey = Color(0xFFFCE3D8)
    val Text = Color(0xFF1A1A1F)
    val Muted = Color(0xFF5C5D66)
    val Muted2 = Color(0xFF6B6C75)
    val Disabled = Color(0xFF9A9BA3)
    val Divider = Color(0xFFE8E5E0)
    val Green = Color(0xFF15803D)
    val Chip = Color(0xFFF1EEEA)
}

private val Scheme = lightColorScheme(
    primary = C.Accent,
    onPrimary = Color.White,
    primaryContainer = C.AccentSoft,
    onPrimaryContainer = C.AccentDark,
    secondary = C.Indigo,
    onSecondary = Color.White,
    secondaryContainer = C.OpBg,
    onSecondaryContainer = C.Indigo,
    tertiary = C.Indigo,
    background = C.Bg,
    onBackground = C.Text,
    surface = C.Surface,
    onSurface = C.Text,
    surfaceVariant = C.KeyGray,
    onSurfaceVariant = C.Muted,
    surfaceContainer = C.Surface,
    surfaceContainerHigh = C.Surface,
    surfaceContainerHighest = C.KeyGray,
    surfaceContainerLow = C.Surface,
    outline = C.Track,
    outlineVariant = C.Divider,
)

@Composable
fun KbTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
