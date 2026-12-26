package az.pekstudios.pekseries.feature.home

import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.testing.repository.FakeNetworkMonitor
import az.pekstudios.pekseries.core.testing.repository.FakeShowRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.FakeUserProfileRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class HomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = FakeShowRepository().apply {
        airingTodayResult = PekResult.Success(listOf(TestData.show(title = "Today")))
        trendingResult = PekResult.Success(listOf(TestData.show(title = "Trending")))
        discoverResult = PekResult.Success(listOf(TestData.show(title = "Filtered")))
    }
    private var isOpen by mutableStateOf(true)

    @Test
    fun `a category takes the filters away`() {
        show()
        chooseComedy()
        compose.onNodeWithText("Filtered").assertIsDisplayed()

        compose.onNodeWithText("Popular").performClick()

        compose.onNodeWithText("Trending").assertIsDisplayed()
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("Genre").assertIsDisplayed()
    }

    /** The list stays when a show is opened, so what is chosen above it has to stay too. */
    @Test
    fun `the category is still chosen after coming back`() {
        show()
        compose.onNodeWithText("Popular").performClick()

        leaveAndComeBack()

        compose.onNodeWithText("Trending").assertIsDisplayed()
        compose.onNodeWithText("Popular").assertIsSelected()
    }

    @Test
    fun `the filters are still chosen after coming back`() {
        show()
        chooseComedy()

        leaveAndComeBack()

        compose.onNodeWithText("Filtered").assertIsDisplayed()
        compose.onNodeWithText("Airing Now").assertIsNotSelected()
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("Comedy").assertIsDisplayed()
    }

    /** Most people never open the settings, so this is where they find out. */
    @Test
    fun `it says that Android blocks the notifications`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)

        show()

        compose.onNodeWithText("Notifications are off").assertIsDisplayed()
    }

    private fun show() {
        val viewModel = HomeViewModel(
            showRepository = repository,
            subscriptionRepository = FakeSubscriptionRepository(),
            userProfileRepository = FakeUserProfileRepository(),
            networkMonitor = FakeNetworkMonitor(),
        )
        compose.setContent { if (isOpen) HomeScreen(viewModel) }
    }

    private fun chooseComedy() {
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("Genre").performClick()
        compose.onNodeWithText("Comedy").performClick()
        compose.onNodeWithText("Apply").performClick()
        compose.waitForIdle()
    }

    private fun leaveAndComeBack() {
        isOpen = false
        compose.waitForIdle()
        isOpen = true
        compose.waitForIdle()
    }
}
