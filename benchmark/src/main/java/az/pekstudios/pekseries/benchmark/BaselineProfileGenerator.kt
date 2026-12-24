package az.pekstudios.pekseries.benchmark

import android.os.Build
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Records which code the app runs on its main screens. Phones compile that code at
 * install time instead of while the user waits. The README says how to run it.
 *
 * It only looks around: nothing here may change the account, because it runs on a
 * real one.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val profileRule = BaselineProfileRule()

    @Test
    fun mainScreens() {
        // Before Android 14 the library resets the app by removing and installing it
        // again, which signs the user out.
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)

        profileRule.collect(packageName = APP_ID, maxIterations = MAX_ITERATIONS) {
            device.executeShellCommand("pm grant $APP_ID android.permission.POST_NOTIFICATIONS")
            pressHome()
            startActivityAndWait()
            waitForContent()
            scrollDownAndUp()

            find(SHOW_CARD).click()
            // The tabs are only on the main screens.
            device.wait(Until.gone(By.text("Watchlist")), TIMEOUT_MS)
            waitForContent()
            // The page is too short to scroll until the episodes are open.
            find(By.textStartsWith("Episodes (")).click()
            scrollDownAndUp()
            device.pressBack()

            listOf("Search", "Watchlist", "Profile", "Home").forEach { tab ->
                find(By.text(tab)).click()
                waitForContent()
            }
        }
    }

    private fun MacrobenchmarkScope.waitForContent() {
        device.waitForIdle()
        device.wait(Until.gone(By.clazz("android.widget.ProgressBar")), TIMEOUT_MS)
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.scrollDownAndUp() {
        // Looked up again each time, because a changed list makes the old one stale.
        listOf(Direction.DOWN, Direction.UP).forEach { direction ->
            val list = find(By.scrollable(true))
            // Clear of the screen edges, where a swipe means "back" or "home".
            list.setGestureMargin(device.displayWidth / GESTURE_MARGIN_PART)
            list.fling(direction)
            device.waitForIdle()
        }
    }

    private fun MacrobenchmarkScope.find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), TIMEOUT_MS)) { "Not on screen: $selector" }

    private companion object {
        val SHOW_CARD: BySelector = By.clickable(true).hasDescendant(By.text(Pattern.compile("(Rating|Premiere).*")))
        const val MAX_ITERATIONS = 6
        const val TIMEOUT_MS = 30_000L
        const val GESTURE_MARGIN_PART = 5
    }
}
