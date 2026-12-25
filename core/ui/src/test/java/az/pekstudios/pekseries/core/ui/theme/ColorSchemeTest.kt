package az.pekstudios.pekseries.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class ColorSchemeTest {

    private val scheme = DarkColorScheme

    @Test
    fun `a component without its own colors gets the app's blue`() {
        assertThat(scheme.primary).isEqualTo(Color(0xFF70D2F7))
        assertThat(scheme.surfaceTint).isEqualTo(scheme.primary)
    }

    @Test
    fun `backgrounds and lines are plain grey, without Material's purple`() {
        val greys = with(scheme) {
            mapOf(
                "background" to background,
                "surface" to surface,
                "surfaceVariant" to surfaceVariant,
                "surfaceDim" to surfaceDim,
                "surfaceBright" to surfaceBright,
                "surfaceContainerLowest" to surfaceContainerLowest,
                "surfaceContainerLow" to surfaceContainerLow,
                "surfaceContainer" to surfaceContainer,
                "surfaceContainerHigh" to surfaceContainerHigh,
                "surfaceContainerHighest" to surfaceContainerHighest,
                "inverseSurface" to inverseSurface,
                "onSurfaceVariant" to onSurfaceVariant,
                "outline" to outline,
                "outlineVariant" to outlineVariant,
            )
        }

        val tinted = greys.filterValues { it.red != it.green || it.green != it.blue }.keys

        assertThat(tinted).isEmpty()
    }

    @Test
    fun `text can be read on every color it belongs to`() {
        val pairs = with(scheme) {
            mapOf(
                "onPrimary" to (onPrimary to primary),
                "onPrimaryContainer" to (onPrimaryContainer to primaryContainer),
                "onSecondary" to (onSecondary to secondary),
                "onSecondaryContainer" to (onSecondaryContainer to secondaryContainer),
                "onTertiary" to (onTertiary to tertiary),
                "onTertiaryContainer" to (onTertiaryContainer to tertiaryContainer),
                "onError" to (onError to error),
                "onErrorContainer" to (onErrorContainer to errorContainer),
                "onBackground" to (onBackground to background),
                "onSurface" to (onSurface to surfaceContainerHighest),
                "onSurfaceVariant" to (onSurfaceVariant to surfaceContainerHigh),
                "inverseOnSurface" to (inverseOnSurface to inverseSurface),
                "inversePrimary" to (inversePrimary to inverseSurface),
                "primary" to (primary to surfaceContainerHigh),
                "secondary" to (secondary to surfaceContainerHigh),
                "tertiary" to (tertiary to surfaceContainerHigh),
                "error" to (error to surfaceContainerHigh),
            )
        }

        pairs.forEach { (name, colors) ->
            val (text, background) = colors
            assertWithMessage(name).that(contrast(text, background)).isAtLeast(READABLE)
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val (dark, light) = listOf(first.luminance(), second.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private companion object {
        /** WCAG AA for normal text. */
        const val READABLE = 4.5f
    }
}
