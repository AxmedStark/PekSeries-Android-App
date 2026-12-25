package az.pekstudios.pekseries.core.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge

/**
 * Lets the screens reach behind the system bars. The bars get light icons, also
 * on a phone in light mode, because the app itself is always dark.
 */
fun ComponentActivity.drawBehindSystemBars() {
    enableEdgeToEdge(
        statusBarStyle = alwaysDark(scrim = Color.TRANSPARENT),
        navigationBarStyle = alwaysDark(scrim = NAVIGATION_BAR_SCRIM),
    )
}

// Not SystemBarStyle.dark(): that also removes the shade Android draws behind the three buttons.
private fun alwaysDark(scrim: Int) = SystemBarStyle.auto(scrim, scrim, detectDarkMode = { true })

/** For Android 9 and older; newer versions draw their own shade. */
private val NAVIGATION_BAR_SCRIM = Color.argb(0x80, 0x12, 0x12, 0x12)
