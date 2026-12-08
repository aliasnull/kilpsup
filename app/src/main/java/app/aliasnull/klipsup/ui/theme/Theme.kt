package app.aliasnull.klipsup.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object KlipsupColors {
    val BgObsidian = Color(0xFF0D0E12)
    val SurfaceCard = Color(0xFF16181E)
    val SurfaceElevated = Color(0xFF1D2028)
    val BorderSubtle = Color(0xFF282C37)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF9CA3AF)
    val TextMuted = Color(0xFF6B7280)

    val AccentCyan = Color(0xFF22D3EE)
    val AccentCyanDim = Color(0xFF134E5E)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentAmberDim = Color(0xFF4B3510)
    val AccentEmerald = Color(0xFF10B981)
    val AccentEmeraldDim = Color(0xFF0D3B2E)
    val AccentSlate = Color(0xFF475569)
    val DangerRed = Color(0xFFEF4444)
}

private val KlipsupDarkScheme = darkColorScheme(
    primary = KlipsupColors.AccentCyan,
    onPrimary = KlipsupColors.BgObsidian,
    secondary = KlipsupColors.AccentAmber,
    onSecondary = KlipsupColors.BgObsidian,
    tertiary = KlipsupColors.AccentEmerald,
    background = KlipsupColors.BgObsidian,
    onBackground = KlipsupColors.TextPrimary,
    surface = KlipsupColors.SurfaceCard,
    onSurface = KlipsupColors.TextPrimary,
    surfaceVariant = KlipsupColors.SurfaceElevated,
    onSurfaceVariant = KlipsupColors.TextSecondary,
    outline = KlipsupColors.BorderSubtle,
    error = KlipsupColors.DangerRed
)

@Composable
fun KlipsupTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KlipsupDarkScheme,
        content = content
    )
}
