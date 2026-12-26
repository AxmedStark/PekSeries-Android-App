package az.pekstudios.pekseries.feature.home

import app.cash.turbine.test
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.testing.repository.FakeNetworkMonitor
import az.pekstudios.pekseries.core.testing.repository.FakeShowRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.FakeUserProfileRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import az.pekstudios.pekseries.core.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeShowRepository()
    private val subscriptions = FakeSubscriptionRepository()
    private val profileRepository = FakeUserProfileRepository()
    private val network = FakeNetworkMonitor()

    private fun viewModel() = HomeViewModel(repository, subscriptions, profileRepository, network)

    @Test
    fun `loads airing today on construction`() = runTest {
        repository.airingTodayResult = PekResult.Success(TestData.shows(3))

        val state = viewModel().uiState.value

        assertThat(state).isInstanceOf(HomeUiState.Success::class.java)
        assertThat((state as HomeUiState.Success).shows).hasSize(3)
    }

    /**
     * The distinction that did not exist before: the repository used to return
     * an empty list for both cases, so the UI could only ever say "nothing here".
     */
    @Test
    fun `an empty result is Empty, not Success with an empty list`() = runTest {
        repository.airingTodayResult = PekResult.Success(emptyList())

        assertThat(viewModel().uiState.value).isEqualTo(HomeUiState.Empty)
    }

    @Test
    fun `a failure surfaces as Error carrying the typed cause`() = runTest {
        repository.airingTodayResult = PekResult.Failure(DataError.Network)

        val state = viewModel().uiState.value

        assertThat(state).isEqualTo(HomeUiState.Error(DataError.Network))
    }

    @Test
    fun `each category reads from its own endpoint`() = runTest {
        repository.trendingResult = PekResult.Success(listOf(TestData.show(title = "Trending")))
        repository.upcomingResult = PekResult.Success(listOf(TestData.show(title = "Upcoming")))
        val vm = viewModel()

        vm.loadEpisodes(HomeCategory.Popular)
        assertThat((vm.uiState.value as HomeUiState.Success).shows.single().title).isEqualTo("Trending")

        vm.loadEpisodes(HomeCategory.Upcoming)
        assertThat((vm.uiState.value as HomeUiState.Success).shows.single().title).isEqualTo("Upcoming")
    }

    @Test
    fun `a filter that is not chosen is not sent`() = runTest {
        repository.discoverResult = PekResult.Success(TestData.shows(1))
        val vm = viewModel()

        vm.applyFilters(HomeFilters())

        assertThat(repository.lastDiscoverArgs).isEqualTo(Triple(null, null, null))
    }

    @Test
    fun `chosen filters are sent as TMDB ids`() = runTest {
        repository.discoverResult = PekResult.Success(TestData.shows(1))
        val vm = viewModel()

        vm.applyFilters(HomeFilters(Genre.Comedy, ShowType.Miniseries, year = 2024))

        assertThat(repository.lastDiscoverArgs).isEqualTo(Triple("35", "2024", "2"))
    }

    @Test
    fun `the greeting follows the profile repository, not FirebaseAuth`() = runTest {
        profileRepository.profileFlow.value =
            profileRepository.profileFlow.value.copy(displayName = "Ahmed Stark")

        // profile is a WhileSubscribed StateFlow, so it only starts collecting
        // upstream once something observes it.
        viewModel().profile.test {
            assertThat(expectMostRecentItem().displayName).isEqualTo("Ahmed Stark")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `retry re-issues the request after a failure`() = runTest {
        repository.airingTodayResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        assertThat(vm.uiState.value).isInstanceOf(HomeUiState.Error::class.java)

        repository.airingTodayResult = PekResult.Success(TestData.shows(2))
        vm.retry()

        assertThat(vm.uiState.value).isInstanceOf(HomeUiState.Success::class.java)
    }

    @Test
    fun `retry repeats the category that failed`() = runTest {
        repository.airingTodayResult = PekResult.Success(listOf(TestData.show(title = "Today")))
        repository.trendingResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        vm.loadEpisodes(HomeCategory.Popular)

        repository.trendingResult = PekResult.Success(listOf(TestData.show(title = "Trending")))
        vm.retry()

        assertThat((vm.uiState.value as HomeUiState.Success).shows.single().title).isEqualTo("Trending")
    }

    @Test
    fun `retry repeats the filters that failed`() = runTest {
        repository.airingTodayResult = PekResult.Success(listOf(TestData.show(title = "Today")))
        repository.discoverResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        vm.applyFilters(HomeFilters(Genre.Comedy, year = 2024))

        repository.lastDiscoverArgs = null
        repository.discoverResult = PekResult.Success(listOf(TestData.show(title = "Filtered")))
        vm.retry()

        assertThat(repository.lastDiscoverArgs).isEqualTo(Triple("35", "2024", null))
        assertThat((vm.uiState.value as HomeUiState.Success).shows.single().title).isEqualTo("Filtered")
    }

    @Test
    fun `a slow earlier load does not replace the newer one`() = runTest {
        val slowResponse = CompletableDeferred<Unit>()
        repository.beforeAiringToday = { slowResponse.await() }
        repository.airingTodayResult = PekResult.Success(listOf(TestData.show(title = "Today")))
        repository.trendingResult = PekResult.Success(listOf(TestData.show(title = "Trending")))
        val vm = viewModel()

        vm.loadEpisodes(HomeCategory.Popular)
        slowResponse.complete(Unit)

        assertThat((vm.uiState.value as HomeUiState.Success).shows.single().title).isEqualTo("Trending")
    }

    @Test
    fun `saved shows appear while the server is asked, then the new ones`() = runTest {
        val server = slowServer()
        repository.savedResult = PekResult.Success(saved)
        repository.airingTodayResult = PekResult.Success(fresh)
        val vm = viewModel()

        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(saved))

        server.complete(Unit)
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(fresh))
    }

    @Test
    fun `a slow saved list does not replace the new one`() = runTest {
        repository.beforeSaved = { delay(1_000) }
        repository.savedResult = PekResult.Success(saved)
        repository.airingTodayResult = PekResult.Success(fresh)
        val vm = viewModel()

        advanceUntilIdle()

        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(fresh))
    }

    @Test
    fun `saved shows stay when the server cannot be reached`() = runTest {
        repository.savedResult = PekResult.Success(saved)
        repository.airingTodayResult = PekResult.Failure(DataError.Network)

        assertThat(viewModel().uiState.value).isEqualTo(HomeUiState.Success(saved, updateFailed = true))
    }

    @Test
    fun `a refresh keeps the shows on screen and asks the server`() = runTest {
        repository.airingTodayResult = PekResult.Success(saved)
        val vm = viewModel()
        val server = slowServer()
        repository.airingTodayResult = PekResult.Success(fresh)

        vm.retry()
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(saved, isRefreshing = true))

        server.complete(Unit)
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(fresh))
    }

    @Test
    fun `a refresh that fails keeps the shows`() = runTest {
        repository.airingTodayResult = PekResult.Success(saved)
        val vm = viewModel()
        repository.airingTodayResult = PekResult.Failure(DataError.Server)

        vm.retry()

        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(saved, updateFailed = true))
    }

    @Test
    fun `old shows are updated by themselves when the connection is back`() = runTest {
        network.isOnline.value = false
        repository.savedResult = PekResult.Success(saved)
        repository.airingTodayResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        assertThat(vm.isOnline.value).isFalse()

        repository.airingTodayResult = PekResult.Success(fresh)
        network.isOnline.value = true

        assertThat(vm.isOnline.value).isTrue()
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(fresh))
    }

    @Test
    fun `an error screen reloads by itself when the connection is back`() = runTest {
        network.isOnline.value = false
        repository.airingTodayResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Error(DataError.Network))

        repository.airingTodayResult = PekResult.Success(fresh)
        network.isOnline.value = true

        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(fresh))
    }

    /** Otherwise every short loss of signal would cost a request. */
    @Test
    fun `shows that are up to date are not loaded again when the connection is back`() = runTest {
        repository.airingTodayResult = PekResult.Success(saved)
        val vm = viewModel()
        repository.airingTodayResult = PekResult.Success(fresh)

        network.isOnline.value = false
        network.isOnline.value = true

        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(saved))
    }

    @Test
    fun `the mark follows a show that is added on its details screen`() = runTest {
        repository.airingTodayResult = PekResult.Success(listOf(TestData.show()))
        val vm = viewModel()

        repository.airingTodayResult = PekResult.Success(listOf(TestData.show(isSubscribed = true)))
        changeSubscription()

        assertThat((vm.uiState.value as HomeUiState.Success).shows.single().isSubscribed).isTrue()
    }

    @Test
    fun `a change loads the chosen category again, not the first one`() = runTest {
        repository.trendingResult = PekResult.Success(listOf(TestData.show(title = "Trending")))
        val vm = viewModel()
        vm.loadEpisodes(HomeCategory.Popular)

        val marked = listOf(TestData.show(title = "Trending", isSubscribed = true))
        repository.trendingResult = PekResult.Success(marked)
        changeSubscription()

        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(marked))
        assertThat(vm.selection.value).isEqualTo(HomeCategory.Popular)
    }

    /** Coming back from a show must not find loading cards, or the list scrolled to the top. */
    @Test
    fun `the shows stay on screen while a change is loaded`() = runTest {
        repository.airingTodayResult = PekResult.Success(saved)
        val vm = viewModel()
        val server = slowServer()
        repository.airingTodayResult = PekResult.Success(fresh)

        changeSubscription()
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(saved))

        server.complete(Unit)
        assertThat(vm.uiState.value).isEqualTo(HomeUiState.Success(fresh))
    }

    private suspend fun changeSubscription() =
        subscriptions.setSubscribed(TvMazeId("1"), TmdbId("1"), subscribed = true)

    private val saved = listOf(TestData.show(title = "Saved"))
    private val fresh = listOf(TestData.show(title = "Fresh"))

    private fun slowServer() = CompletableDeferred<Unit>().also { answer ->
        repository.beforeAiringToday = { answer.await() }
    }
}
