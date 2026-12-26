package az.pekstudios.pekseries.feature.search

import app.cash.turbine.test
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.testing.repository.FakeShowRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import az.pekstudios.pekseries.core.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    // Standard (not Unconfined) so debounce's virtual clock can be driven.
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeShowRepository()
    private val subscriptions = FakeSubscriptionRepository()

    private fun viewModel() = SearchViewModel(repository, subscriptions)

    @Test
    fun `starts Idle and issues no request`() = runTest {
        val vm = viewModel()

        assertThat(vm.uiState.value).isEqualTo(SearchUiState.Idle)
        assertThat(repository.searchQueries).isEmpty()
    }

    @Test
    fun `a query shorter than three characters never reaches the network`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            assertThat(awaitItem()).isEqualTo(SearchUiState.Idle)

            vm.onQueryChange("br")
            advanceTimeBy(1_000)

            assertThat(repository.searchQueries).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a settled query produces results`() = runTest {
        repository.searchResult = PekResult.Success(TestData.shows(2))
        val vm = viewModel()

        vm.uiState.test {
            assertThat(awaitItem()).isEqualTo(SearchUiState.Idle)

            vm.onQueryChange("breaking bad")
            advanceTimeBy(1_000)

            val states = buildList {
                add(awaitItem())
                add(awaitItem())
            }
            assertThat(states.last()).isInstanceOf(SearchUiState.Success::class.java)
            assertThat(repository.searchQueries).containsExactly("breaking bad")
            cancelAndIgnoreRemainingEvents()
        }
    }

    /**
     * The bug this replaced: with a manual job-cancel plus delay(500), a slow
     * response for an earlier query could resolve after a newer one and
     * overwrite it. debounce + flatMapLatest means only the final query is sent.
     */
    @Test
    fun `rapid typing debounces to a single request for the final query`() = runTest {
        repository.searchResult = PekResult.Success(TestData.shows(1))
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()

            vm.onQueryChange("bre")
            advanceTimeBy(100)
            vm.onQueryChange("brea")
            advanceTimeBy(100)
            vm.onQueryChange("breaking")
            advanceTimeBy(1_000)

            assertThat(repository.searchQueries).containsExactly("breaking")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no results reports Empty with the query that found nothing`() = runTest {
        repository.searchResult = PekResult.Success(emptyList())
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()
            vm.onQueryChange("zzzzzz")
            advanceTimeBy(1_000)

            awaitItem() // Loading
            assertThat(awaitItem()).isEqualTo(SearchUiState.Empty("zzzzzz"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failed search reports the typed error instead of an empty list`() = runTest {
        repository.searchResult = PekResult.Failure(DataError.RateLimited)
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()
            vm.onQueryChange("anything")
            advanceTimeBy(1_000)

            awaitItem() // Loading
            assertThat(awaitItem()).isEqualTo(SearchUiState.Error(DataError.RateLimited))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `retry sends the same query again`() = runTest {
        repository.searchResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()
            vm.onQueryChange("dark")
            advanceTimeBy(1_000)
            awaitItem() // Loading
            assertThat(awaitItem()).isEqualTo(SearchUiState.Error(DataError.Network))

            repository.searchResult = PekResult.Success(TestData.shows(1))
            vm.retry()
            advanceTimeBy(1_000)

            assertThat(repository.searchQueries).containsExactly("dark", "dark")
            assertThat(expectMostRecentItem()).isInstanceOf(SearchUiState.Success::class.java)
        }
    }

    @Test
    fun `queries are trimmed before being sent`() = runTest {
        repository.searchResult = PekResult.Success(TestData.shows(1))
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()
            vm.onQueryChange("  dark  ")
            advanceTimeBy(1_000)

            assertThat(repository.searchQueries).containsExactly("dark")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `the mark follows a show that is added on its details screen`() = runTest {
        repository.searchResult = PekResult.Success(listOf(TestData.show()))
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()
            vm.onQueryChange("dark")
            awaitItem() // Loading
            assertThat(awaitItem()).isEqualTo(SearchUiState.Success(listOf(TestData.show())))

            val marked = listOf(TestData.show(isSubscribed = true))
            repository.searchResult = PekResult.Success(marked)
            changeSubscription()

            // Not Loading: the results stay on screen until the new ones are here.
            assertThat(awaitItem()).isEqualTo(SearchUiState.Success(marked))
        }
    }

    @Test
    fun `the results stay if searching again after a change fails`() = runTest {
        repository.searchResult = PekResult.Success(TestData.shows(2))
        val vm = viewModel()

        vm.uiState.test {
            awaitItem()
            vm.onQueryChange("dark")
            awaitItem() // Loading
            awaitItem() // Success

            repository.searchResult = PekResult.Failure(DataError.Network)
            changeSubscription()
            advanceTimeBy(1_000)

            assertThat(repository.searchQueries).containsExactly("dark", "dark")
            expectNoEvents()
        }
    }

    private suspend fun changeSubscription() =
        subscriptions.setSubscribed(TvMazeId("1"), TmdbId("1"), subscribed = true)
}
