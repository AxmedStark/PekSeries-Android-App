package az.pekstudios.pekseries.core.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.datastore.UserPreferences
import az.pekstudios.pekseries.core.datastore.UserPreferencesDataSource
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserProfileRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val notifications = mockk<NotificationDao> { coEvery { deleteNotifications(any()) } returns 2 }

    /**
     * Otherwise the next account on this phone would start with the name of the last one.
     * The notifications stay for when their account signs in again.
     */
    @Test
    fun `clearing the phone removes the settings and keeps the list of notifications`() = runTest(
        UnconfinedTestDispatcher(),
    ) {
        val preferences = preferences()
        preferences.setDisplayNameOverride("Jane")
        preferences.setPushEnabled(false)
        val repository = repository(preferences)

        repository.clearLocalData()

        assertThat(preferences.userPreferences.first()).isEqualTo(UserPreferences())
        coVerify(exactly = 0) { notifications.deleteNotifications(any()) }
    }

    @Test
    fun `the notifications of a deleted account can be removed`() = runTest(UnconfinedTestDispatcher()) {
        repository(preferences()).deleteNotificationHistory("user-1")

        coVerify(exactly = 1) { notifications.deleteNotifications("user-1") }
    }

    private fun TestScope.preferences() = UserPreferencesDataSource(
        PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tempFolder.root.resolve("prefs.preferences_pb")
        },
    )

    private fun repository(preferences: UserPreferencesDataSource) =
        UserProfileRepositoryImpl(mockk(), preferences, FakeSubscriptionRepository(), notifications)
}
