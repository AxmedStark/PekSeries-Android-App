package az.pekstudios.pekseries.feature.notifications

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.database.NotificationEntity
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class NotificationsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val auth = FakeAuthRepository().apply { signInAs(ANNA) }
    private val dao = FakeNotificationDao()
    private val notification =
        NotificationEntity(accountId = ANNA, title = "Severance", body = "S2 E8 is out", showId = "1")

    @Test
    fun `the list is not called empty before it was read`() {
        show()
        compose.onNodeWithText(EMPTY).assertDoesNotExist()

        dao.saved.tryEmit(emptyList())
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
    }

    @Test
    fun `the bin empties the list`() {
        dao.saved.tryEmit(listOf(notification))
        show()
        compose.onNodeWithText("Severance").assertIsDisplayed()

        compose.onNodeWithContentDescription("Delete all notifications").performClick()

        compose.onNodeWithText("Severance").assertDoesNotExist()
        compose.onNodeWithText(EMPTY).assertIsDisplayed()
    }

    /** Two people can share a phone. */
    @Test
    fun `everyone sees and empties only their own list`() {
        dao.saved.tryEmit(listOf(notification, notification.copy(accountId = BEN, title = "Silo")))
        show()
        compose.onNodeWithText("Severance").assertIsDisplayed()
        compose.onNodeWithText("Silo").assertDoesNotExist()
        compose.onNodeWithContentDescription("Delete all notifications").performClick()

        auth.signInAs(BEN)

        compose.onNodeWithText("Silo").assertIsDisplayed()
    }

    @Test
    fun `the list is back when its account signs in again`() {
        dao.saved.tryEmit(listOf(notification))
        show()

        auth.signInAs(null)
        compose.onNodeWithText("Severance").assertDoesNotExist()

        auth.signInAs(ANNA)
        compose.onNodeWithText("Severance").assertIsDisplayed()
    }

    @Test
    fun `every button has a name for screen readers`() {
        dao.saved.tryEmit(listOf(notification))
        show()

        val nameless = hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)
        compose.onAllNodes(nameless).assertCountEquals(0)
    }

    /** "No notifications yet" alone would sound as if there were no new episodes. */
    @Test
    fun `it says that Android blocks the notifications`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        dao.saved.tryEmit(emptyList())

        show()

        compose.onNodeWithText("Notifications are off").assertIsDisplayed()
    }

    private fun show() {
        val viewModel = NotificationsViewModel(auth, dao)
        compose.setContent { NotificationsScreen(onBack = {}, viewModel = viewModel) }
    }

    private class FakeNotificationDao : NotificationDao {
        val saved = MutableSharedFlow<List<NotificationEntity>>(replay = 1)

        override fun getNotifications(accountId: String): Flow<List<NotificationEntity>> =
            saved.map { all -> all.filter { it.accountId == accountId } }

        override suspend fun insertNotification(notification: NotificationEntity) = 1L

        override suspend fun deleteNotifications(accountId: String): Int {
            val (deleted, kept) = saved.first().partition { it.accountId == accountId }
            saved.emit(kept)
            return deleted.size
        }
    }

    private companion object {
        const val EMPTY = "No notifications yet"
        const val ANNA = "user-anna"
        const val BEN = "user-ben"
    }
}
