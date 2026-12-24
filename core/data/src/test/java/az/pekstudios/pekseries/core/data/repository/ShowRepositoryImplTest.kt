package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.getOrNull
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.network.CacheRule
import az.pekstudios.pekseries.core.network.remote.SearchResponseItem
import az.pekstudios.pekseries.core.network.remote.TmdbApi
import az.pekstudios.pekseries.core.network.remote.TmdbFindResponse
import az.pekstudios.pekseries.core.network.remote.TmdbResponse
import az.pekstudios.pekseries.core.network.remote.TmdbShowDetailDto
import az.pekstudios.pekseries.core.network.remote.TmdbShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import az.pekstudios.pekseries.core.network.remote.TvMazeExternalsDto
import az.pekstudios.pekseries.core.network.remote.TvMazeShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeShowEpisodeDto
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

        assertThat(shows.map { it.id }).containsExactly(TmdbId("1"), TmdbId("2")).inOrder()
    }

    @Test
    fun `a subscribed show is marked by its TMDB id`() = runTest {
        givenPage(1, 2)
        subscriptions.subscribedTmdbIdsResult = PekResult.Success(setOf(TmdbId("2")))

        val shows = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.filter { it.isSubscribed }.map { it.id }).containsExactly(TmdbId("2"))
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

        assertThat((saved + fresh).map { it.id }).containsExactly(TmdbId("1"), TmdbId("2")).inOrder()
    }

    /** The list uses the ids as keys, and Compose crashes on two equal keys. */
    @Test
    fun `a show that is listed twice appears once`() = runTest {
        givenPage(1, 2, 1)

        val shows = (repository.getAiringToday(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.map { it.id }).containsExactly(TmdbId("1"), TmdbId("2")).inOrder()
    }

    /** The normal request reuses an answer for as long as the server allows, so it has no rule. */
    @Test
    fun `only saved episodes are limited to what is on the phone`() = runTest {
        coEvery { tvMazeApi.getShowEpisodes("1", null) } returns listOf(episodeDto(1), episodeDto(2))
        coEvery { tvMazeApi.getShowEpisodes("1", CacheRule.SAVED_ONLY) } returns listOf(episodeDto(1))

        val fromServer = repository.getEpisodes(TvMazeId("1")).getOrNull()
        val saved = repository.getEpisodes(TvMazeId("1"), savedOnly = true).getOrNull()

        // The newest episode comes first.
        assertThat(fromServer?.map { it.id }).containsExactly("2", "1").inOrder()
        assertThat(saved?.map { it.id }).containsExactly("1")
    }

    @Test
    fun `only saved details are limited to what is on the phone`() = runTest {
        coEvery { tmdbApi.getShowDetails("1", any(), null, any(), any()) } returns detailsDto("new")
        coEvery { tmdbApi.getShowDetails("1", any(), CacheRule.SAVED_ONLY, any(), any()) } returns detailsDto("saved")

        assertThat(repository.getShowDetails(TmdbId("1")).getOrNull()?.title).isEqualTo("new")
        assertThat(repository.getShowDetails(TmdbId("1"), savedOnly = true).getOrNull()?.title).isEqualTo("saved")
    }

    @Test
    fun `the TVMaze id is found by the IMDb id first`() = runTest {
        coEvery { tvMazeApi.getTvMazeShowByImdb("tt1", null) } returns mazeShow(10)

        assertThat(
            repository.findTvMazeId(details(imdbId = "tt1", tvdbId = 2)),
        ).isEqualTo(PekResult.Success(TvMazeId("10")))
    }

    @Test
    fun `the TVMaze id is found by the TVDB id if IMDb has no match`() = runTest {
        coEvery { tvMazeApi.getTvMazeShowByImdb("tt1", null) } throws httpError(404)
        coEvery { tvMazeApi.getTvMazeShowByTvdb(2, null) } returns mazeShow(20)

        assertThat(
            repository.findTvMazeId(details(imdbId = "tt1", tvdbId = 2)),
        ).isEqualTo(PekResult.Success(TvMazeId("20")))
    }

    @Test
    fun `the TVMaze id is found by the exact name if there is no other id`() = runTest {
        coEvery { tvMazeApi.searchSeries("Dark", null) } returns
            listOf(SearchResponseItem(1.0, mazeShow(1, "Dark Matter")), SearchResponseItem(0.9, mazeShow(30, "dark")))

        assertThat(
            repository.findTvMazeId(details(imdbId = "", tvdbId = null)),
        ).isEqualTo(PekResult.Success(TvMazeId("30")))
    }

    @Test
    fun `a show that TVMaze does not have is not found`() = runTest {
        coEvery { tvMazeApi.searchSeries("Dark", null) } returns emptyList()

        assertThat(repository.findTvMazeId(details())).isEqualTo(PekResult.Failure(DataError.NotFound))
    }

    /** Only the saved answers are stubbed, so asking the server would fail this test. */
    @Test
    fun `every way to find a saved TVMaze id stays on the phone`() = runTest {
        coEvery { tvMazeApi.getTvMazeShowByImdb("tt1", CacheRule.SAVED_ONLY) } throws httpError(504)
        coEvery { tvMazeApi.getTvMazeShowByTvdb(2, CacheRule.SAVED_ONLY) } throws httpError(504)
        coEvery { tvMazeApi.searchSeries("Dark", CacheRule.SAVED_ONLY) } returns
            listOf(SearchResponseItem(1.0, mazeShow(30, "Dark")))

        assertThat(repository.findTvMazeId(details(imdbId = "tt1", tvdbId = 2), savedOnly = true))
            .isEqualTo(PekResult.Success(TvMazeId("30")))
    }

    /** Only the saved answers are stubbed, so asking the server would fail this test. */
    @Test
    fun `a saved TMDB id is found without asking the server`() = runTest {
        coEvery { tvMazeApi.getShowById("10", CacheRule.SAVED_ONLY) } returns
            mazeShow(10).copy(externals = TvMazeExternalsDto(imdb = "tt1", thetvdb = null))
        coEvery { tmdbApi.findByExternalId("tt1", any(), CacheRule.SAVED_ONLY, any()) } returns
            TmdbFindResponse(listOf(listItem(1000)))

        assertThat(repository.findTmdbId(TvMazeId("10"), savedOnly = true)).isEqualTo(PekResult.Success(TmdbId("1000")))
    }

    private fun details(imdbId: String? = null, tvdbId: Int? = null) =
        TestData.details(title = "Dark").copy(imdbId = imdbId, tvdbId = tvdbId)

    private fun mazeShow(id: Int, name: String = "Dark") = TvMazeShowDto(id = id, name = name, image = null)

    private fun episodeDto(id: Int) = TvMazeShowEpisodeDto(
        id = id,
        name = "Episode $id",
        season = 1,
        number = id,
        airdate = null,
        airstamp = null,
        runtime = null,
    )

    private fun detailsDto(name: String) = TmdbShowDetailDto(
        id = 1,
        name = name,
        overview = null,
        poster_path = null,
        backdrop_path = null,
        vote_average = null,
        genres = null,
        videos = null,
        external_ids = null,
    )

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
