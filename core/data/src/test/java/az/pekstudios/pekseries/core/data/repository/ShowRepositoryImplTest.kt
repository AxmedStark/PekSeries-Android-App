package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.network.CacheRule
import az.pekstudios.pekseries.core.network.remote.TmdbApi
import az.pekstudios.pekseries.core.network.remote.TmdbResponse
import az.pekstudios.pekseries.core.network.remote.TmdbShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.TestData
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ShowRepositoryImplTest {

    private val tmdbApi = mockk<TmdbApi>()
    private val tvMazeApi = mockk<TvMazeApi>()
    private val subscriptions = FakeSubscriptionRepository()
    private val repository = ShowRepositoryImpl(tmdbApi, tvMazeApi, subscriptions)

    /** [tvMazeApi] has no stubs, so a lookup per show would fail this test. */
    @Test
    fun `a page is shown without looking up each show`() = runTest {
        givenPage(1, 2)

        val shows = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.map { it.id }).containsExactly("1", "2").inOrder()
    }

    @Test
    fun `a subscribed show is marked by its TMDB id`() = runTest {
        givenPage(1, 2)
        subscriptions.subscribedTmdbIdsResult = PekResult.Success(setOf("2"))

        val shows = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.filter { it.isSubscribed }.map { it.id }).containsExactly("2")
    }

    @Test
    fun `shows still appear when the subscriptions cannot be read`() = runTest {
        givenPage(1)
        subscriptions.subscribedTmdbIdsResult = PekResult.Failure(DataError.Unauthenticated)

        val shows = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.map { it.isSubscribed }).containsExactly(false)
    }

    @Test
    fun `a page that fails to load is a failure, not an empty list`() = runTest {
        coEvery { tmdbApi.getAiringToday(any(), any(), any()) } throws httpError(429)

        assertThat(repository.getAiringToday(LoadFrom.Server)).isEqualTo(PekResult.Failure(DataError.RateLimited))
    }

    @Test
    fun `a failed page does not wait for the subscriptions`() = runTest {
        coEvery { tmdbApi.getAiringToday(any(), any(), any()) } throws httpError(500)
        subscriptions.beforeSubscribedTmdbIds = { delay(60_000) }

        assertThat(repository.getAiringToday(LoadFrom.Server)).isEqualTo(PekResult.Failure(DataError.Server))

        assertThat(testScheduler.currentTime).isEqualTo(0)
    }

    @Test
    fun `a saved page is read from the phone and a server page is always asked for`() = runTest {
        coEvery { tmdbApi.getAiringToday(any(), CacheRule.SAVED_ONLY, any()) } returns TmdbResponse(listOf(listItem(1)))
        coEvery { tmdbApi.getAiringToday(any(), CacheRule.ASK_SERVER, any()) } returns TmdbResponse(listOf(listItem(2)))

        val saved = (repository.getAiringToday(LoadFrom.Saved) as PekResult.Success).data
        val fresh = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat((saved + fresh).map { it.id }).containsExactly("1", "2").inOrder()
    }

    /** The list uses the ids as keys, and Compose crashes on two equal keys. */
    @Test
    fun `a show that is listed twice appears once`() = runTest {
        givenPage(1, 2, 1)

        val shows = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.map { it.id }).containsExactly("1", "2").inOrder()
    }

    /** The normal request reuses an answer for as long as the server allows, so it has no rule. */
    @Test
    fun `only saved episodes are limited to what is on the phone`() = runTest {
        coEvery { tvMazeApi.getShowEpisodes("1", null) } returns listOf(TestData.episode("new"))
        coEvery { tvMazeApi.getShowEpisodes("1", CacheRule.SAVED_ONLY) } returns listOf(TestData.episode("saved"))

        assertThat(repository.getEpisodes("1")).isEqualTo(PekResult.Success(listOf(TestData.episode("new"))))
        assertThat(
            repository.getEpisodes("1", savedOnly = true),
        ).isEqualTo(PekResult.Success(listOf(TestData.episode("saved"))))
    }

    private fun givenPage(vararg ids: Int) {
        coEvery { tmdbApi.getAiringToday(any(), any(), any()) } returns TmdbResponse(ids.map(::listItem))
    }

    private fun listItem(id: Int) = TmdbShowDto(
        id = id,
        name = "Show $id",
        poster_path = null,
        backdrop_path = null,
        first_air_date = null,
        vote_average = null,
        genre_ids = null,
    )

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))
}
