package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.TvMazeShowDto
import az.pekstudios.pekseries.core.network.remote.TmdbApi
import az.pekstudios.pekseries.core.network.remote.TmdbExternalIdsDto
import az.pekstudios.pekseries.core.network.remote.TmdbResponse
import az.pekstudios.pekseries.core.network.remote.TmdbShowDetailDto
import az.pekstudios.pekseries.core.network.remote.TmdbShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ShowRepositoryImplTest {

    private val tmdbApi = mockk<TmdbApi>()
    private val tvMazeApi = mockk<TvMazeApi>()
    private val repository = ShowRepositoryImpl(tmdbApi, tvMazeApi, FakeSubscriptionRepository())

    /** Every lookup failing used to look like "nothing airs today". */
    @Test
    fun `a page whose every lookup is rate limited is a failure, not an empty list`() = runTest {
        givenPage(1, 2)
        coEvery { tvMazeApi.getTvMazeShowByImdb(any()) } throws httpError(429)
        coEvery { tvMazeApi.searchSeries(any()) } throws httpError(429)

        assertThat(repository.getAiringToday()).isEqualTo(PekResult.Failure(DataError.RateLimited))
    }

    @Test
    fun `a show that fails to resolve does not hide the ones that did`() = runTest {
        givenPage(1, 2)
        coEvery { tvMazeApi.getTvMazeShowByImdb("tt1") } throws httpError(429)
        coEvery { tvMazeApi.getTvMazeShowByImdb("tt2") } returns TvMazeShowDto(20, "Show 2", image = null)
        coEvery { tvMazeApi.searchSeries(any()) } throws httpError(429)

        val shows = (repository.getAiringToday() as PekResult.Success).data

        assertThat(shows.map { it.id }).containsExactly("2")
    }

    @Test
    fun `a page with no TVMaze matches is empty, not a failure`() = runTest {
        givenPage(1, 2)
        coEvery { tvMazeApi.getTvMazeShowByImdb(any()) } throws httpError(404)
        coEvery { tvMazeApi.searchSeries(any()) } returns emptyList()

        assertThat(repository.getAiringToday()).isEqualTo(PekResult.Success(emptyList<Any>()))
    }

    private fun givenPage(vararg ids: Int) {
        coEvery { tmdbApi.getAiringToday(any(), any()) } returns TmdbResponse(ids.map(::listItem))
        ids.forEach { id ->
            coEvery { tmdbApi.getShowDetails(id.toString(), any(), any(), any()) } returns details(id)
        }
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

    private fun details(id: Int) = TmdbShowDetailDto(
        id = id,
        name = "Show $id",
        overview = null,
        poster_path = null,
        backdrop_path = null,
        vote_average = null,
        genres = null,
        videos = null,
        external_ids = TmdbExternalIdsDto(imdb_id = "tt$id", tvdb_id = null),
    )

    private fun httpError(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody(null)))
}
