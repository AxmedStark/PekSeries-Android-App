package az.pekstudios.pekseries.core.work

import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.database.NotificationEntity
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class NotificationHistoryTest {

    private val auth = FakeAuthRepository()
    private val saved = mutableListOf<NotificationEntity>()
    private val dao = mockk<NotificationDao> { coEvery { insertNotification(capture(saved)) } returns 1 }
    private val history = NotificationHistory(auth, dao)

    @Test
    fun `a notification is kept for the signed-in user`() = runTest {
        auth.signInAs("user-1")

        assertThat(history.add("Severance", "S2 E8", TvMazeId("42"))).isTrue()

        val notification = saved.single()
        assertThat(notification.accountId).isEqualTo("user-1")
        assertThat(notification.title).isEqualTo("Severance")
        assertThat(notification.body).isEqualTo("S2 E8")
        assertThat(notification.showId).isEqualTo("42")
    }

    /** Logging out ends the topics, but a phone that is offline gets a last push after that. */
    @Test
    fun `a notification for nobody is neither kept nor wanted`() = runTest {
        auth.signInAs(null)

        assertThat(history.add("Severance", "S2 E8", TvMazeId("42"))).isFalse()

        assertThat(saved).isEmpty()
    }

    @Test
    fun `a notification that cannot be saved is still wanted`() = runTest {
        auth.signInAs("user-1")
        coEvery { dao.insertNotification(any()) } throws IllegalStateException("disk full")

        assertThat(history.add("Severance", "S2 E8", TvMazeId("42"))).isTrue()
    }
}
