package az.pekstudios.pekseries.core.ui.theme

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.view.ContextThemeWrapper
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.use
import androidx.core.view.WindowCompat
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekseries.core.ui.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What the phone draws around the screens: the window while the app starts, and the system bars. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "notnight")
class AppWindowTest {

    @Test
    fun `the window is as dark as the screens while the app starts`() {
        val context = ContextThemeWrapper(
            ApplicationProvider.getApplicationContext<Context>(),
            R.style.Theme_PekSeries,
        )

        val background = context.obtainStyledAttributes(intArrayOf(android.R.attr.windowBackground))
            .use { it.getDrawable(0) }

        assertThat((background as? ColorDrawable)?.color).isEqualTo(DarkBg.toArgb())
    }

    @Test
    fun `the system bars have light icons on a phone in light mode`() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.drawBehindSystemBars()

        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        assertThat(bars.isAppearanceLightStatusBars).isFalse()
        assertThat(bars.isAppearanceLightNavigationBars).isFalse()
    }
}
