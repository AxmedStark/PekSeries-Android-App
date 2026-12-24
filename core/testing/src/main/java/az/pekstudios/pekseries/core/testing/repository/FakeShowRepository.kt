package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowDetails

/**
 * Hand-written fake rather than a mock: the tests care about what the ViewModel
 * does with success/empty/failure, and a fake expresses those three cases
 * without a stubbing DSL in every test.
 */
class FakeShowRepository : ShowRepository {

    /** Answers every [LoadFrom.Saved] list request. By default nothing is saved. */
    var savedResult: PekResult<List<Show>> = PekResult.Failure(DataError.Server)

    /** Runs before a saved airing today list answers. */
    var beforeSaved: suspend () -> Unit = {}

    var airingTodayResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var trendingResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var upcomingResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var discoverResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var searchResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var detailsResult: PekResult<ShowDetails> = PekResult.Success(TestData.details())
    var episodesResult: PekResult<List<Episode>> = PekResult.Success(emptyList())
    var tvMazeIdResult: PekResult<String> = PekResult.Success("1")
    var tmdbIdResult: PekResult<String> = PekResult.Success("1")

    /** Answer requests for saved data. By default nothing is saved. */
    var savedDetailsResult: PekResult<ShowDetails> = PekResult.Failure(DataError.Server)
    var savedTvMazeIdResult: PekResult<String> = PekResult.Failure(DataError.Server)
    var savedTmdbIdResult: PekResult<String> = PekResult.Failure(DataError.Server)

    /** Runs before the server answers with the details; suspend in it to simulate a slow response. */
    var beforeDetails: suspend () -> Unit = {}

    /** Per-show overrides of [tmdbIdResult], by TVMaze id. */
    val tmdbIdsByTvMazeId = mutableMapOf<String, PekResult<String>>()

    /** Runs before airing today answers; suspend in it to simulate a slow response. */
    var beforeAiringToday: suspend () -> Unit = {}

    /** Per-show episode overrides, for the watch-stats tests. */
    val episodesById = mutableMapOf<String, List<Episode>>()

    /** Answer requests for saved episodes, by TVMaze id. A show missing here has nothing saved. */
    val savedEpisodesById = mutableMapOf<String, List<Episode>>()

    var lastDiscoverArgs: Triple<String?, String?, String?>? = null
    val searchQueries = mutableListOf<String>()

    override suspend fun getAiringToday(from: LoadFrom): PekResult<List<Show>> {
        if (from == LoadFrom.Saved) {
            beforeSaved()
            return savedResult
        }
        beforeAiringToday()
        return airingTodayResult
    }

    override suspend fun getTrending(from: LoadFrom) = if (from == LoadFrom.Saved) savedResult else trendingResult

    override suspend fun getUpcomingPremieres(from: LoadFrom) =
        if (from == LoadFrom.Saved) savedResult else upcomingResult

    override suspend fun discover(
        genreId: String?,
        year: String?,
        typeId: String?,
        from: LoadFrom,
    ): PekResult<List<Show>> {
        if (from == LoadFrom.Saved) return savedResult
        lastDiscoverArgs = Triple(genreId, year, typeId)
        return discoverResult
    }

    override suspend fun search(query: String): PekResult<List<Show>> {
        searchQueries += query
        return searchResult
    }

    override suspend fun getShowDetails(tmdbId: String, savedOnly: Boolean): PekResult<ShowDetails> {
        if (savedOnly) return savedDetailsResult
        beforeDetails()
        return detailsResult
    }

    override suspend fun getEpisodes(tvMazeId: String, savedOnly: Boolean): PekResult<List<Episode>> {
        val episodes = if (savedOnly) savedEpisodesById[tvMazeId] else episodesById[tvMazeId]
        return when {
            episodes != null -> PekResult.Success(episodes)
            savedOnly -> PekResult.Failure(DataError.Server)
            else -> episodesResult
        }
    }

    override suspend fun findTvMazeId(details: ShowDetails, savedOnly: Boolean) =
        if (savedOnly) savedTvMazeIdResult else tvMazeIdResult

    override suspend fun findTmdbId(tvMazeId: String, savedOnly: Boolean) =
        if (savedOnly) savedTmdbIdResult else tmdbIdsByTvMazeId[tvMazeId] ?: tmdbIdResult

    fun failEverythingWith(error: DataError) {
        val failure = PekResult.Failure(error)
        airingTodayResult = failure
        trendingResult = failure
        upcomingResult = failure
        discoverResult = failure
        searchResult = failure
        detailsResult = failure
        episodesResult = failure
    }
}
