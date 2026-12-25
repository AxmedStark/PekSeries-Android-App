package az.pekstudios.pekseries.feature.notifications

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.database.NotificationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class NotificationsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val dao = FakeNotificationDao()
    private val notification = NotificationEntity(title = "Severance", body = "S2 E8 is out", showId = "1")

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

    @Test
    fun `every button has a name for screen readers`() {
        dao.saved.tryEmit(listOf(notification))
        show()

        val nameless = hasClickAction() and SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)
        compose.onAllNodes(nameless).assertCountEquals(0)
    }

    private fun show() {
        val viewModel = NotificationsViewModel(dao)
        compose.setContent { NotificationsScreen(onBack = {}, viewModel = viewModel) }
    }

    private class FakeNotificationDao : NotificationDao {
        val saved = MutableSharedFlow<List<NotificationEntity>>(replay = 1)

        override fun getAllNotifications(): Flow<List<NotificationEntity>> = saved

        override suspend fun insertNotification(notification: NotificationEntity) = 1L

        override suspend fun deleteAllNotifications(): Int {
            saved.emit(emptyList())
            return 1
        }
    }

    private companion object {
        const val EMPTY = "No notifications yet"
    }
}
