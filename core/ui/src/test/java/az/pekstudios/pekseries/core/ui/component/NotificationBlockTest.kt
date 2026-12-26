package az.pekstudios.pekseries.core.ui.component

import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Android drops the notifications without a word, so the app has to say it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NotificationBlockTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val notifications get() = checkNotNull(compose.activity.getSystemService<NotificationManager>())
    private val processes get() = checkNotNull(compose.activity.getSystemService<ActivityManager>())

    @Test
    fun `nothing is said while notifications can arrive`() {
        notifications.createNotificationChannel(channel(NotificationManager.IMPORTANCE_HIGH))
        show()

        compose.onNodeWithText(OFF).assertDoesNotExist()
        compose.onNodeWithText(RESTRICTED).assertDoesNotExist()
    }

    @Test
    fun `notifications that are off lead to their settings`() {
        shadowOf(notifications).setNotificationsEnabled(false)
        show()

        compose.onNodeWithText(OFF).assertIsDisplayed().performClick()

        assertThat(opened.action).isEqualTo(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        assertThat(opened.getStringExtra(Settings.EXTRA_APP_PACKAGE)).isEqualTo(compose.activity.packageName)
    }

    /** The app itself is still allowed then, so its own settings page would look fine. */
    @Test
    fun `a kind of notification that is off leads to its settings`() {
        notifications.createNotificationChannel(channel(NotificationManager.IMPORTANCE_NONE))
        show()

        compose.onNodeWithText(OFF).assertIsDisplayed().performClick()

        assertThat(opened.action).isEqualTo(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        assertThat(opened.getStringExtra(Settings.EXTRA_CHANNEL_ID)).isEqualTo("episodes")
        assertThat(opened.getStringExtra(Settings.EXTRA_APP_PACKAGE)).isEqualTo(compose.activity.packageName)
    }

    @Test
    fun `restricted battery use leads to the app's settings`() {
        shadowOf(processes).setBackgroundRestricted(true)
        show()

        compose.onNodeWithText(RESTRICTED).assertIsDisplayed().performClick()

        assertThat(opened.action).isEqualTo(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        assertThat(opened.dataString).isEqualTo("package:" + compose.activity.packageName)
    }

    @Test
    fun `it is gone after coming back from the settings`() {
        shadowOf(notifications).setNotificationsEnabled(false)
        show()
        compose.onNodeWithText(OFF).assertIsDisplayed()

        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        shadowOf(notifications).setNotificationsEnabled(true)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        compose.onNodeWithText(OFF).assertDoesNotExist()
    }

    private fun show() = compose.setContent { rememberNotificationBlock()?.let { NotificationBlockCard(it) } }

    private val opened: Intent get() = shadowOf(compose.activity).peekNextStartedActivity()

    private fun channel(importance: Int) = NotificationChannel("episodes", "New episodes", importance)

    private companion object {
        const val OFF = "Notifications are off"
        const val RESTRICTED = "Battery use is restricted"
    }
}
