package az.pekstudios.pekseries.feature.detail

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.testing.repository.FakeNetworkMonitor
import az.pekstudios.pekseries.core.testing.repository.FakeShowRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import az.pekstudios.pekseries.core.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val shows = FakeShowRepository()
    private val subscriptions = FakeSubscriptionRepository()

    private val network = FakeNetworkMonitor()

    private fun viewModel() = DetailViewModel(shows, subscriptions, network)

    @Test
    fun `a TMDB id loads details and episodes`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details(title = "Dark"))
        shows.episodesResult = PekResult.Success(listOf(TestData.episode()))
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        val state = vm.uiState.value
        assertThat(state.details?.title).isEqualTo("Dark")
        assertThat(state.episodes).hasSize(1)
        assertThat(state.canSubscribe).isTrue()
        assertThat(state.isLoading).isFalse()
    }

    /** A push carries the TVMaze id, so it has to be translated first. */
    @Test
    fun `a TVMaze id is resolved to a TMDB id first`() = runTest {
        shows.tmdbIdResult = PekResult.Success(TmdbId("555"))
        shows.detailsResult = PekResult.Success(TestData.details(title = "From Push"))
        val vm = viewModel()

        vm.loadEpisodes(TvMazeId("42"))

        assertThat(vm.uiState.value.details?.title).isEqualTo("From Push")
    }

    @Test
    fun `an unresolvable id reports NotFound rather than spinning forever`() = runTest {
        shows.tmdbIdResult = PekResult.Failure(DataError.NotFound)
        val vm = viewModel()

        vm.loadEpisodes(TvMazeId("unknown"))

        assertThat(vm.uiState.value.isLoading).isFalse()
        assertThat(vm.uiState.value.error).isEqualTo(DataError.NotFound)
    }

    @Test
    fun `a failure loading details stops the load and reports the cause`() = runTest {
        shows.detailsResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        assertThat(vm.uiState.value.error).isEqualTo(DataError.Network)
        assertThat(vm.uiState.value.isLoading).isFalse()
    }

    /** Details are still useful even when the show cannot be subscribed to. */
    @Test
    fun `details still render when no TVMaze id can be found`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details(title = "Obscure"))
        shows.tvMazeIdResult = PekResult.Failure(DataError.NotFound)
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        assertThat(vm.uiState.value.details?.title).isEqualTo("Obscure")
        assertThat(vm.uiState.value.cannotSubscribe).isTrue()
        assertThat(vm.uiState.value.isLoading).isFalse()
        assertThat(vm.uiState.value.updateFailed).isFalse()
    }

    @Test
    fun `everything saved is shown while the server is asked`() = runTest {
        givenSaved()
        holdServer()
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        val state = vm.uiState.value
        assertThat(state.details?.title).isEqualTo("Saved")
        assertThat(state.episodes).hasSize(1)
        assertThat(state.isSubscribed).isTrue()
        assertThat(state.canSubscribe).isTrue()
    }

    @Test
    fun `a show opened from a push is shown from saved data too`() = runTest {
        givenSaved()
        shows.savedTmdbIdResult = PekResult.Success(TmdbId("123"))
        holdServer()
        val vm = viewModel()

        vm.loadEpisodes(TvMazeId("1"))

        assertThat(vm.uiState.value.details?.title).isEqualTo("Saved")
        assertThat(vm.uiState.value.episodes).hasSize(1)
    }

    @Test
    fun `the answer of the server replaces the saved one`() = runTest {
        givenSaved()
        shows.detailsResult = PekResult.Success(TestData.details(title = "New"))
        shows.episodesResult = PekResult.Success(listOf(TestData.episode("2"), TestData.episode("1")))
        subscriptions.isSubscribedResult = PekResult.Success(false)
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        val state = vm.uiState.value
        assertThat(state.details?.title).isEqualTo("New")
        assertThat(state.episodes).hasSize(2)
        assertThat(state.isSubscribed).isFalse()
        assertThat(state.isLoading).isFalse()
        assertThat(state.updateFailed).isFalse()
    }

    @Test
    fun `saved data stays with a note if the server cannot be asked`() = runTest {
        givenSaved()
        shows.detailsResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        val state = vm.uiState.value
        assertThat(state.details?.title).isEqualTo("Saved")
        assertThat(state.episodes).hasSize(1)
        assertThat(state.updateFailed).isTrue()
        assertThat(state.error).isNull()
        assertThat(state.isLoading).isFalse()
    }

    @Test
    fun `saved episodes stay if only the new ones cannot be loaded`() = runTest {
        givenSaved()
        shows.episodesResult = PekResult.Failure(DataError.RateLimited)
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))

        assertThat(vm.uiState.value.episodes).hasSize(1)
        assertThat(vm.uiState.value.updateFailed).isTrue()
    }

    /** "Unavailable for this show" is a fact about the show, so it needs an answer first. */
    @Test
    fun `a show is not called unavailable while loading or if the lookup failed`() = runTest {
        val answer = holdServer()
        shows.tvMazeIdResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))
        assertThat(vm.uiState.value.cannotSubscribe).isFalse()

        answer.complete(Unit)
        assertThat(vm.uiState.value.cannotSubscribe).isFalse()
        assertThat(vm.uiState.value.updateFailed).isTrue()
    }

    /** The button would say "Add" for a show that may already be added. */
    @Test
    fun `there is no subscribe button until the subscription is known`() = runTest {
        givenSaved()
        subscriptions.savedIsSubscribedResult = PekResult.Failure(DataError.Network)
        val answer = holdServer()
        val vm = viewModel()

        vm.loadEpisodes(TmdbId("123"))
        assertThat(vm.uiState.value.canSubscribe).isFalse()

        answer.complete(Unit)
        assertThat(vm.uiState.value.canSubscribe).isTrue()
    }

    @Test
    fun `a show that failed to load is loaded when the connection is back`() = runTest {
        network.isOnline.value = false
        shows.detailsResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        shows.detailsResult = PekResult.Success(TestData.details(title = "New"))
        network.isOnline.value = true

        assertThat(vm.uiState.value.details?.title).isEqualTo("New")
        assertThat(vm.uiState.value.error).isNull()
    }

    @Test
    fun `an up to date show is not loaded again when the connection is back`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details(title = "First"))
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        shows.detailsResult = PekResult.Success(TestData.details(title = "Second"))
        network.isOnline.value = false
        network.isOnline.value = true

        assertThat(vm.uiState.value.details?.title).isEqualTo("First")
    }

    @Test
    fun `retry loads the show again`() = runTest {
        shows.detailsResult = PekResult.Failure(DataError.Server)
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        shows.detailsResult = PekResult.Success(TestData.details(title = "New"))
        vm.retry()

        assertThat(vm.uiState.value.details?.title).isEqualTo("New")
    }

    /** Turning the phone asks for the same show again. */
    @Test
    fun `the show on screen stays while it is asked for again`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details(title = "Dark"))
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        holdServer()
        vm.loadEpisodes(TmdbId("123"))

        assertThat(vm.uiState.value.details?.title).isEqualTo("Dark")
    }

    @Test
    fun `a tap during the update waits for the answer of the server`() = runTest {
        givenSaved()
        subscriptions.isSubscribedResult = PekResult.Success(true)
        subscriptions.toggleResult = PekResult.Success(false)
        val answer = holdServer()
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        vm.toggleSubscription()
        assertThat(subscriptions.toggleCount).isEqualTo(0)

        answer.complete(Unit)
        assertThat(subscriptions.toggleCount).isEqualTo(1)
        assertThat(vm.uiState.value.isSubscribed).isFalse()
    }

    /** Added on another phone meanwhile: a toggle now would remove it. */
    @Test
    fun `a tap does nothing if the update already brought what was asked for`() = runTest {
        givenSaved()
        subscriptions.savedIsSubscribedResult = PekResult.Success(false)
        subscriptions.isSubscribedResult = PekResult.Success(true)
        val answer = holdServer()
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        vm.toggleSubscription()
        answer.complete(Unit)

        assertThat(subscriptions.toggleCount).isEqualTo(0)
        assertThat(vm.uiState.value.isSubscribed).isTrue()
    }

    @Test
    fun `a second tap does not undo the first one while it is running`() = runTest {
        val answer = CompletableDeferred<Unit>()
        subscriptions.beforeToggle = { answer.await() }
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        vm.toggleSubscription()
        vm.toggleSubscription()
        answer.complete(Unit)

        assertThat(subscriptions.toggleCount).isEqualTo(1)
    }

    @Test
    fun `toggling subscription reflects the new state`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details())
        subscriptions.isSubscribedResult = PekResult.Success(false)
        subscriptions.toggleResult = PekResult.Success(true)
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        vm.toggleSubscription()

        assertThat(vm.uiState.value.isSubscribed).isTrue()
        assertThat(subscriptions.lastToggle).isEqualTo(TvMazeId("1") to TmdbId("123"))
    }

    @Test
    fun `a failed toggle reports the error and leaves the state alone`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details())
        subscriptions.isSubscribedResult = PekResult.Success(false)
        subscriptions.toggleResult = PekResult.Failure(DataError.Unauthenticated)
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))

        vm.toggleSubscription()

        assertThat(vm.uiState.value.isSubscribed).isFalse()
        assertThat(vm.uiState.value.error).isEqualTo(DataError.Unauthenticated)
    }

    @Test
    fun `the error of a failed toggle goes away when the next one works`() = runTest {
        shows.detailsResult = PekResult.Success(TestData.details())
        subscriptions.toggleResult = PekResult.Failure(DataError.Server)
        val vm = viewModel()
        vm.loadEpisodes(TmdbId("123"))
        vm.toggleSubscription()

        subscriptions.toggleResult = PekResult.Success(true)
        vm.toggleSubscription()

        assertThat(vm.uiState.value.isSubscribed).isTrue()
        assertThat(vm.uiState.value.error).isNull()
    }

    @Test
    fun `toggling before a show is loaded is a no-op`() = runTest {
        val vm = viewModel()

        vm.toggleSubscription()

        assertThat(vm.uiState.value.isSubscribed).isFalse()
    }

    private fun givenSaved() {
        shows.savedDetailsResult = PekResult.Success(TestData.details(title = "Saved"))
        shows.savedTvMazeIdResult = PekResult.Success(TvMazeId("1"))
        shows.savedEpisodesById[TvMazeId("1")] = listOf(TestData.episode())
        subscriptions.savedIsSubscribedResult = PekResult.Success(true)
    }

    /** The server answers once the returned value is completed. */
    private fun holdServer() = CompletableDeferred<Unit>().also { answer -> shows.beforeDetails = { answer.await() } }
}
