package az.pekstudios.pekseries.feature.watchlist

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.testing.repository.FakeNetworkMonitor
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import az.pekstudios.pekseries.core.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class WatchlistViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeSubscriptionRepository()

    @Test
    fun `loads upcoming and subscriptions on construction`() = runTest {
        repository.upcomingResult = PekResult.Success(TestData.shows(2))
        repository.subscribedShowsResult = PekResult.Success(TestData.shows(3))

        val state = viewModel().uiState.value

        assertThat(state.upcoming).hasSize(2)
        assertThat(state.subscriptions).hasSize(3)
        assertThat(state.isInitialLoading).isFalse()
        assertThat(state.error).isNull()
    }

    /**
     * Previously loadData caught into an empty block, so a failure left the old
     * lists on screen and the user was never told anything had gone wrong.
     */
    @Test
    fun `a failure is surfaced rather than swallowed`() = runTest {
        repository.upcomingResult = PekResult.Failure(DataError.Network)
        repository.subscribedShowsResult = PekResult.Failure(DataError.Network)

        val state = viewModel().uiState.value

        assertThat(state.error).isEqualTo(DataError.Network)
        assertThat(state.isInitialLoading).isFalse()
    }

    @Test
    fun `a partial failure keeps the half that loaded`() = runTest {
        repository.upcomingResult = PekResult.Success(TestData.shows(2))
        repository.subscribedShowsResult = PekResult.Failure(DataError.RateLimited)

        val state = viewModel().uiState.value

        assertThat(state.upcoming).hasSize(2)
        assertThat(state.error).isEqualTo(DataError.RateLimited)
    }

    @Test
    fun `signed out reports Unauthenticated instead of an empty watchlist`() = runTest {
        repository.upcomingResult = PekResult.Failure(DataError.Unauthenticated)
        repository.subscribedShowsResult = PekResult.Failure(DataError.Unauthenticated)

        val state = viewModel().uiState.value

        assertThat(state.error).isEqualTo(DataError.Unauthenticated)
        assertThat(state.isEmpty).isTrue()
    }

    @Test
    fun `retry clears a previous error once the call succeeds`() = runTest {
        repository.upcomingResult = PekResult.Failure(DataError.Network)
        repository.subscribedShowsResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        assertThat(vm.uiState.value.error).isNotNull()

        repository.upcomingResult = PekResult.Success(TestData.shows(1))
        repository.subscribedShowsResult = PekResult.Success(TestData.shows(1))
        vm.retry()

        assertThat(vm.uiState.value.error).isNull()
        assertThat(vm.uiState.value.isRefreshing).isFalse()
    }

    /** Without this the screen said "No subscriptions yet" until the answer came. */
    @Test
    fun `retry without any lists shows that they are loading`() = runTest {
        givenServer(PekResult.Failure(DataError.Network))
        val vm = viewModel()

        repository.beforeSubscribedShows = { awaitCancellation() }
        vm.retry()

        assertThat(vm.uiState.value.isInitialLoading).isTrue()
    }

    @Test
    fun `isEmpty reflects both lists`() = runTest {
        repository.upcomingResult = PekResult.Success(emptyList())
        repository.subscribedShowsResult = PekResult.Success(emptyList())

        assertThat(viewModel().uiState.value.isEmpty).isTrue()
    }

    @Test
    fun `saved lists appear while the server is asked, then the new ones`() = runTest {
        givenSaved()
        givenServer(PekResult.Success(TestData.shows(4)))
        val server = CompletableDeferred<Unit>()
        repository.beforeSubscribedShows = { server.await() }
        val vm = viewModel()

        assertThat(vm.uiState.value)
            .isEqualTo(WatchlistUiState(TestData.shows(1), TestData.shows(3), isInitialLoading = false))

        server.complete(Unit)
        assertThat(vm.uiState.value)
            .isEqualTo(WatchlistUiState(TestData.shows(4), TestData.shows(4), isInitialLoading = false))
    }

    @Test
    fun `saved lists stay when the server cannot be reached`() = runTest {
        givenSaved()
        givenServer(PekResult.Failure(DataError.Network))

        val state = viewModel().uiState.value

        assertThat(state.subscriptions).hasSize(3)
        assertThat(state.updateFailed).isTrue()
        assertThat(state.error).isNull()
    }

    /** Firestore answers with an empty list if it has nothing saved, which is not "no subscriptions". */
    @Test
    fun `an empty saved list is not shown`() = runTest {
        repository.savedShowsResult = PekResult.Success(emptyList())
        repository.savedUpcomingResult = PekResult.Success(emptyList())
        repository.beforeSubscribedShows = { awaitCancellation() }

        assertThat(viewModel().uiState.value.isInitialLoading).isTrue()
    }

    @Test
    fun `a refresh that fails keeps the lists`() = runTest {
        givenServer(PekResult.Success(TestData.shows(2)))
        val vm = viewModel()
        givenServer(PekResult.Failure(DataError.Server))

        vm.retry()

        val state = vm.uiState.value
        assertThat(state.subscriptions).hasSize(2)
        assertThat(state.updateFailed).isTrue()
        assertThat(state.error).isNull()
        assertThat(state.isRefreshing).isFalse()
    }

    @Test
    fun `old lists are updated by themselves when the connection is back`() = runTest {
        network.isOnline.value = false
        givenSaved()
        givenServer(PekResult.Failure(DataError.Network))
        val vm = viewModel()

        givenServer(PekResult.Success(TestData.shows(4)))
        network.isOnline.value = true

        assertThat(vm.uiState.value.subscriptions).hasSize(4)
        assertThat(vm.uiState.value.updateFailed).isFalse()
    }

    @Test
    fun `lists that are up to date are not loaded again when the connection is back`() = runTest {
        givenServer(PekResult.Success(TestData.shows(2)))
        val vm = viewModel()
        givenServer(PekResult.Success(TestData.shows(4)))

        network.isOnline.value = false
        network.isOnline.value = true

        assertThat(vm.uiState.value.subscriptions).hasSize(2)
    }

    /** The view model lives on while a show is open, so nothing else would load the lists again. */
    @Test
    fun `a show added on its details screen appears by itself`() = runTest {
        givenServer(PekResult.Success(TestData.shows(2)))
        val vm = viewModel()

        givenServer(PekResult.Success(TestData.shows(3)))
        repository.setSubscribed(TvMazeId("3"), TmdbId("3000"), subscribed = true)

        assertThat(vm.uiState.value)
            .isEqualTo(WatchlistUiState(TestData.shows(3), TestData.shows(3), isInitialLoading = false))
    }

    @Test
    fun `the lists stay on screen while a change is loaded`() = runTest {
        givenServer(PekResult.Success(TestData.shows(2)))
        val vm = viewModel()

        repository.beforeSubscribedShows = { awaitCancellation() }
        repository.setSubscribed(TvMazeId("3"), TmdbId("3000"), subscribed = true)

        assertThat(vm.uiState.value)
            .isEqualTo(WatchlistUiState(TestData.shows(2), TestData.shows(2), isInitialLoading = false))
    }

    private val network = FakeNetworkMonitor()

    private fun viewModel() = WatchlistViewModel(repository, network)

    private fun givenSaved() {
        repository.savedUpcomingResult = PekResult.Success(TestData.shows(1))
        repository.savedShowsResult = PekResult.Success(TestData.shows(3))
    }

    private fun givenServer(result: PekResult<List<Show>>) {
        repository.upcomingResult = result
        repository.subscribedShowsResult = result
    }
}
