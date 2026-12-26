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
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UserProfileRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val notifications = mockk<NotificationDao> { coEvery { deleteAllNotifications() } returns 2 }

    /** Otherwise the next account on this phone would start with the name and notifications of the last one. */
    @Test
    fun `clearing the phone removes the settings and the list of notifications`() = runTest(
        UnconfinedTestDispatcher(),
    ) {
        val preferences = UserPreferencesDataSource(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                tempFolder.root.resolve("prefs.preferences_pb")
            },
        )
        preferences.setDisplayNameOverride("Jane")
        preferences.setPushEnabled(false)
        val repository = UserProfileRepositoryImpl(mockk(), preferences, FakeSubscriptionRepository(), notifications)

        repository.clearLocalData()

        assertThat(preferences.userPreferences.first()).isEqualTo(UserPreferences())
        coVerify(exactly = 1) { notifications.deleteAllNotifications() }
    }
}
