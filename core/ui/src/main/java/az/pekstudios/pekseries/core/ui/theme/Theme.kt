package az.pekstudios.pekseries.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * Every color a Material component can take by itself, so that none of them
 * falls back to Material's purple. Only the error reds are Material's own.
 */
internal val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = DarkBg,
    primaryContainer = Primary.asContainer(),
    onPrimaryContainer = Primary,
    inversePrimary = Color(0xFF006780),
    secondary = PekYellow,
    onSecondary = DarkBg,
    // Blue, not yellow: Material uses this pair for whatever is selected.
    secondaryContainer = Primary.asContainer(),
    onSecondaryContainer = Primary,
    tertiary = PekTeal,
    onTertiary = DarkBg,
    tertiaryContainer = PekTeal.asContainer(),
    onTertiaryContainer = PekTeal,
    background = DarkBg,
    onBackground = TextPrimary,
    surface = DarkBg,
    onSurface = TextPrimary,
    surfaceVariant = Color.DarkGray,
    onSurfaceVariant = TextSecondary,
    inverseSurface = Color.White,
    inverseOnSurface = DarkBg,
    outline = Color.Gray,
    outlineVariant = Color.DarkGray,
    surfaceBright = Color.DarkGray,
    surfaceDim = DarkBg,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkBg,
    surfaceContainer = CardBg,
    surfaceContainerHigh = CardBg,
    surfaceContainerHighest = Color.DarkGray,
)

private fun Color.asContainer() = copy(alpha = 0.2f).compositeOver(DarkBg)

/** Always dark, also on a phone in light mode. */
@Composable
fun PekSeriesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content,
    )
}
