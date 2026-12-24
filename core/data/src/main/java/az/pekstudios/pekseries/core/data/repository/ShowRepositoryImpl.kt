package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.data.mapper.showId
import az.pekstudios.pekseries.core.data.mapper.toEpisode
import az.pekstudios.pekseries.core.data.mapper.toShow
import az.pekstudios.pekseries.core.data.mapper.toShowDetails
import az.pekstudios.pekseries.core.data.runCatchingData
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.getOrDefault
import az.pekstudios.pekseries.core.domain.getOrNull
import az.pekstudios.pekseries.core.domain.map
import az.pekstudios.pekseries.core.domain.orNotFound
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.ShowRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Episode
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.ShowDetails
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.network.BuildConfig
import az.pekstudios.pekseries.core.network.remote.TmdbApi
import az.pekstudios.pekseries.core.network.remote.TmdbShowDto
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShowRepositoryImpl @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val tvMazeApi: TvMazeApi,
    private val subscriptionRepository: SubscriptionRepository,
) : ShowRepository {

    private val apiKey = BuildConfig.TMDB_API_KEY

    override suspend fun getAiringToday(from: LoadFrom): PekResult<List<Show>> =
        loadPage("getAiringToday", from, isNew = true) { tmdbApi.getAiringToday(apiKey, it).results }

    override suspend fun getTrending(from: LoadFrom): PekResult<List<Show>> =
        loadPage("getTrending", from) { tmdbApi.getTrending(apiKey, it).results }

    override suspend fun getUpcomingPremieres(from: LoadFrom): PekResult<List<Show>> =
        loadPage("getUpcomingPremieres", from) { tmdbApi.getOnTheAir(apiKey, it).results }

    override suspend fun discover(
        genreId: String?,
        year: String?,
        typeId: String?,
        from: LoadFrom,
    ): PekResult<List<Show>> = loadPage("discover", from) { cacheRule ->
        tmdbApi.discoverShows(
            apiKey = apiKey,
            cacheRule = cacheRule,
            genreIds = genreId,
            year = year,
            type = typeId,
        ).results
    }

    override suspend fun search(query: String): PekResult<List<Show>> = runCatchingData("search") {
        val subscribedIds = subscriptionRepository.getSubscribedIds(LoadFrom.Server).getOrDefault(emptySet())
        tvMazeApi.searchSeries(query).map { item ->
            item.show.toShow(isSubscribed = item.show.showId in subscribedIds)
        }
    }

    override suspend fun getShowDetails(tmdbId: TmdbId, savedOnly: Boolean): PekResult<ShowDetails> =
        runCatchingData("getShowDetails") {
            tmdbApi.getShowDetails(tmdbId.value, apiKey, savedOnlyRule(savedOnly)).toShowDetails()
        }

    override suspend fun getEpisodes(tvMazeId: TvMazeId, savedOnly: Boolean): PekResult<List<Episode>> =
        runCatchingData("getEpisodes") {
            tvMazeApi.getShowEpisodes(tvMazeId.value, savedOnlyRule(savedOnly)).map { it.toEpisode() }.reversed()
        }

    /**
     * Resolved by external id where available, falling back to a name search.
     * Each strategy is attempted separately because TVMaze answers a miss with
     * 404 rather than an empty body.
     */
    override suspend fun findTvMazeId(details: ShowDetails, savedOnly: Boolean): PekResult<TvMazeId> {
        val cacheRule = savedOnlyRule(savedOnly)

        val byExternalId = details.imdbId?.takeIf(String::isNotEmpty)?.let { imdb ->
            runCatchingData("findTvMazeId(imdb)") { tvMazeApi.getTvMazeShowByImdb(imdb, cacheRule) }.getOrNull()
        } ?: details.tvdbId?.let { tvdb ->
            runCatchingData("findTvMazeId(tvdb)") { tvMazeApi.getTvMazeShowByTvdb(tvdb, cacheRule) }.getOrNull()
        }
        if (byExternalId != null) return PekResult.Success(byExternalId.showId)

        return runCatchingData("findTvMazeId(search)") {
            tvMazeApi.searchSeries(details.title, cacheRule)
                .firstOrNull { it.show.name.equals(details.title, ignoreCase = true) }
                ?.show?.showId
        }.orNotFound()
    }

    override suspend fun findTmdbId(tvMazeId: TvMazeId, savedOnly: Boolean): PekResult<TmdbId> =
        runCatchingData("findTmdbId") {
            val cacheRule = savedOnlyRule(savedOnly)
            val imdbId = tvMazeApi.getShowById(tvMazeId.value, cacheRule).externals?.imdb
            if (imdbId.isNullOrEmpty()) {
                null
            } else {
                tmdbApi.findByExternalId(imdbId, apiKey, cacheRule).tv_results.firstOrNull()?.showId
            }
        }.orNotFound()

    /**
     * Loads a page of TMDB shows and marks the ones the user is subscribed to.
     * The two requests run side by side, and a failure to read the subscriptions
     * only costs the marks, not the page.
     */
    private suspend fun loadPage(
        tag: String,
        from: LoadFrom,
        isNew: Boolean = false,
        request: suspend (cacheRule: String) -> List<TmdbShowDto>,
    ): PekResult<List<Show>> = coroutineScope {
        val subscribedIds = async { subscriptionRepository.getSubscribedTmdbIds(from).getOrDefault(emptySet()) }

        val page = runCatchingData(tag) { request(from.cacheRule()) }
        if (page is PekResult.Failure) subscribedIds.cancel()

        page.map { dtos ->
            val subscribed = subscribedIds.await()
            dtos.distinctBy { it.id }
                .take(PAGE_LIMIT)
                .map { it.toShow(isNew = isNew, isSubscribed = it.showId in subscribed) }
        }
    }

    private companion object {
        const val PAGE_LIMIT = 15
    }
}
