package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import az.pekstudios.pekseries.core.testing.repository.FakeShowRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TmdbIdBackfillTest {

    private val auth = FakeAuthRepository()
    private val shows = FakeShowRepository()
    private val subscriptions = FakeSubscriptionRepository()

    private fun TestScope.startBackfill() = TmdbIdBackfill(auth, shows, subscriptions, backgroundScope).start()

    @Test
    fun `an old subscription gets its TMDB id`() = runTest(UnconfinedTestDispatcher()) {
        auth.setSignedIn(true)
        subscriptions.idsWithoutTmdbIdResult = PekResult.Success(setOf("10"))
        shows.tmdbIdsByTvMazeId["10"] = PekResult.Success("1000")

        startBackfill()

        assertThat(subscriptions.savedTmdbIds).containsExactly("10", "1000")
    }

    @Test
    fun `nothing happens until the user signs in`() = runTest(UnconfinedTestDispatcher()) {
        auth.setSignedIn(false)
        subscriptions.idsWithoutTmdbIdResult = PekResult.Success(setOf("10"))
        startBackfill()
        assertThat(subscriptions.savedTmdbIds).isEmpty()

        auth.setSignedIn(true)

        assertThat(subscriptions.savedTmdbIds.keys).containsExactly("10")
    }

    @Test
    fun `a show TMDB does not know is skipped`() = runTest(UnconfinedTestDispatcher()) {
        auth.setSignedIn(true)
        subscriptions.idsWithoutTmdbIdResult = PekResult.Success(linkedSetOf("10", "20"))
        shows.tmdbIdsByTvMazeId["10"] = PekResult.Failure(DataError.NotFound)
        shows.tmdbIdsByTvMazeId["20"] = PekResult.Success("2000")

        startBackfill()

        assertThat(subscriptions.savedTmdbIds).containsExactly("20", "2000")
    }

    /** Asking on would only make a rate limit or a lost connection worse. */
    @Test
    fun `a failing server stops the backfill until the next start`() = runTest(UnconfinedTestDispatcher()) {
        auth.setSignedIn(true)
        subscriptions.idsWithoutTmdbIdResult = PekResult.Success(linkedSetOf("10", "20"))
        shows.tmdbIdsByTvMazeId["10"] = PekResult.Failure(DataError.RateLimited)
        shows.tmdbIdsByTvMazeId["20"] = PekResult.Success("2000")

        startBackfill()

        assertThat(subscriptions.savedTmdbIds).isEmpty()
    }
}
