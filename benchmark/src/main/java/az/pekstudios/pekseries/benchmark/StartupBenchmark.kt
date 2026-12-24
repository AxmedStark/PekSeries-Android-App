package az.pekstudios.pekseries.benchmark

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

internal const val APP_ID = "az.pekstudios.pekseries"

/**
 * How long the app takes to open when it is not running yet.
 *
 * Signed in, "initial display" is the first frame and "full display" is Home with
 * its shows loaded, network included. Signed out, it opens the login screen, so
 * only compare runs from the same state.
 */
@RunWith(AndroidJUnit4::class)
class StartupBenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    /** Right after an install from anywhere but Play: nothing is compiled yet. */
    @Test
    fun coldStartWithoutCompilation() = coldStart(CompilationMode.None())

    /** After an install from Play, which compiles what the baseline profile lists. */
    @Test
    fun coldStartWithBaselineProfile() = coldStart(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun coldStart(compilationMode: CompilationMode) = benchmarkRule.measureRepeated(
        packageName = APP_ID,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = compilationMode,
        startupMode = StartupMode.COLD,
        iterations = 10,
        // Otherwise the permission dialog covers the app and stops its drawing.
        setupBlock = {
            device.executeShellCommand("pm grant $APP_ID android.permission.POST_NOTIFICATIONS")
        },
    ) {
        pressHome()
        startActivityAndWait()
        // The trace ends with this block, so stay until the shows are there.
        device.wait(Until.gone(By.clazz("android.widget.ProgressBar")), LOADING_TIMEOUT_MS)
        // The app reports "fully drawn" just after the indicator disappears.
        device.waitForIdle()
    }

    private companion object {
        const val LOADING_TIMEOUT_MS = 30_000L
    }
}
