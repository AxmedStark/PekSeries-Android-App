package az.pekstudios.pekseries.feature.watchlist

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.model.ShowId
import az.pekstudios.pekseries.core.testing.repository.TestData
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WatchlistContentTest {

    @get:Rule
    val compose = createComposeRule()

    private var refreshes = 0
    private var retries = 0
    private val opened = mutableListOf<ShowId>()

    @Test
    fun `lists that could not be loaded are not called empty`() {
        show(WatchlistUiState(isInitialLoading = false, error = DataError.Network))

        compose.onNodeWithText("No upcoming episodes").assertDoesNotExist()
        compose.onNodeWithText("Retry").performClick()

        assertThat(retries).isEqualTo(1)
    }

    @Test
    fun `an error is only shown in place of the list that is missing`() {
        show(WatchlistUiState(upcoming = TestData.shows(1), isInitialLoading = false, error = DataError.Server))

        compose.onNodeWithText("Show 1").assertIsDisplayed()
        compose.onNodeWithText("Retry").assertDoesNotExist()

        compose.onNodeWithText("Subscriptions").performClick()
        compose.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun `an empty list can be pulled down to refresh`() {
        show(WatchlistUiState(isInitialLoading = false))

        compose.onNodeWithText("No upcoming episodes").performTouchInput { swipeDown(endY = bottom + 1_000f) }
        compose.waitForIdle()

        assertThat(refreshes).isEqualTo(1)
    }

    @Test
    fun `a tap opens the show in both lists`() {
        val (first, second) = TestData.shows(2)
        show(WatchlistUiState(upcoming = listOf(first), subscriptions = listOf(second), isInitialLoading = false))

        compose.onNodeWithText("Show 1").performClick()
        compose.onNodeWithText("Subscriptions").performClick()
        compose.onNodeWithText("Show 2").performClick()

        assertThat(opened).containsExactly(first.id, second.id).inOrder()
    }

    private fun show(state: WatchlistUiState) = compose.setContent {
        WatchlistContent(
            uiState = state,
            isOnline = true,
            onRefresh = { refreshes++ },
            onRetry = { retries++ },
            onShowClick = { opened += it },
        )
    }
}
