package az.pekstudios.pekseries.core.domain.usecase

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.model.WatchStats
import az.pekstudios.pekseries.core.testing.repository.FakeShowRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class GetWatchStatsUseCaseTest {

    private lateinit var subscriptions: FakeSubscriptionRepository
    private lateinit var shows: FakeShowRepository
    private lateinit var useCase: GetWatchStatsUseCase

    @Before
    fun setUp() {
        subscriptions = FakeSubscriptionRepository()
        shows = FakeShowRepository()
        useCase = GetWatchStatsUseCase(subscriptions, shows)
    }

    @Test
    fun `returns zeroes when nothing is subscribed`() = runTest {
        subscriptions.subscribedIdsResult = PekResult.Success(emptySet())

        val result = useCase(LoadFrom.Server)

        assertThat(result).isEqualTo(PekResult.Success(WatchStats.EMPTY))
    }

    @Test
    fun `sums real episode runtimes across every subscribed show`() = runTest {
        subscriptions.subscribedIdsResult = PekResult.Success(
            setOf(TvMazeId("1"), TvMazeId("2")),
        )
        shows.episodesById[TvMazeId("1")] =
            listOf(TestData.episode("1", runtime = 30), TestData.episode("2", runtime = 30))
        shows.episodesById[TvMazeId("2")] = listOf(TestData.episode("3", runtime = 60))

        val stats = (useCase(LoadFrom.Server) as PekResult.Success).data

        assertThat(stats.seriesCount).isEqualTo(2)
        assertThat(stats.episodeCount).isEqualTo(3)
        assertThat(stats.totalMinutes).isEqualTo(120)
        assertThat(stats.totalHours).isEqualTo(2)
    }

    /**
     * Guards the regression that motivated this use case: Watchlist used to
     * assume 45 minutes for every episode while Profile summed real runtimes,
     * so the same account showed different totals on different screens.
     */
    @Test
    fun `falls back to 45 minutes only for episodes missing a runtime`() = runTest {
        subscriptions.subscribedIdsResult = PekResult.Success(setOf(TvMazeId("1")))
        shows.episodesById[TvMazeId("1")] = listOf(
            TestData.episode("1", runtime = 10),
            TestData.episode("2", runtime = null),
        )

        val stats = (useCase(LoadFrom.Server) as PekResult.Success).data

        assertThat(stats.totalMinutes).isEqualTo(55)
    }

    @Test
    fun `a failure fetching episodes does not sink the whole calculation`() = runTest {
        subscriptions.subscribedIdsResult = PekResult.Success(setOf(TvMazeId("1")))
        shows.episodesResult = PekResult.Failure(DataError.Network)

        val stats = (useCase(LoadFrom.Server) as PekResult.Success).data

        assertThat(stats.seriesCount).isEqualTo(1)
        assertThat(stats.episodeCount).isEqualTo(0)
    }

    @Test
    fun `propagates a failure to load subscriptions`() = runTest {
        subscriptions.subscribedIdsResult = PekResult.Failure(DataError.Unauthenticated)

        assertThat(useCase(LoadFrom.Server)).isEqualTo(PekResult.Failure(DataError.Unauthenticated))
    }

    @Test
    fun `saved stats are counted without asking the server`() = runTest {
        subscriptions.savedIdsResult = PekResult.Success(setOf(TvMazeId("1")))
        subscriptions.beforeSubscribedIds = { throw AssertionError("asked the server") }
        shows.savedEpisodesById[TvMazeId("1")] = listOf(TestData.episode("1", runtime = 60))
        shows.episodesById[TvMazeId("1")] =
            listOf(TestData.episode("1", runtime = 60), TestData.episode("2", runtime = 60))

        assertThat(useCase(LoadFrom.Saved))
            .isEqualTo(PekResult.Success(WatchStats(seriesCount = 1, episodeCount = 1, totalMinutes = 60)))
    }

    /** A total without one of the shows would jump up a moment later. */
    @Test
    fun `there are no saved stats if one show has nothing saved`() = runTest {
        subscriptions.savedIdsResult = PekResult.Success(setOf(TvMazeId("1"), TvMazeId("2")))
        shows.savedEpisodesById[TvMazeId("1")] = listOf(TestData.episode("1", runtime = 60))

        assertThat(useCase(LoadFrom.Saved)).isEqualTo(PekResult.Failure(DataError.Server))
    }

    /** Firestore answers with its own copy offline, so the ids load while every episode list fails. */
    @Test
    fun `saved episodes are counted for a show the server cannot answer for`() = runTest {
        subscriptions.subscribedIdsResult = PekResult.Success(setOf(TvMazeId("1")))
        shows.episodesResult = PekResult.Failure(DataError.Network)
        shows.savedEpisodesById[TvMazeId("1")] = listOf(TestData.episode("1", runtime = 60))

        val stats = (useCase(LoadFrom.Server) as PekResult.Success).data

        assertThat(stats.episodeCount).isEqualTo(1)
    }
}
