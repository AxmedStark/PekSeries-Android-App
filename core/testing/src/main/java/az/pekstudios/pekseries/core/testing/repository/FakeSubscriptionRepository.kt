package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Show

class FakeSubscriptionRepository : SubscriptionRepository {

    var subscribedShowsResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var upcomingResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var subscribedIdsResult: PekResult<Set<String>> = PekResult.Success(emptySet())
    var subscribedTmdbIdsResult: PekResult<Set<String>> = PekResult.Success(emptySet())
    var idsWithoutTmdbIdResult: PekResult<Set<String>> = PekResult.Success(emptySet())
    var isSubscribedResult: PekResult<Boolean> = PekResult.Success(false)
    var toggleResult: PekResult<Boolean> = PekResult.Success(true)
    var topicsResult: PekResult<Unit> = PekResult.Success(Unit)

    /** Runs before the TMDB ids are answered; suspend in it to simulate a slow response. */
    var beforeSubscribedTmdbIds: suspend () -> Unit = {}

    /** TVMaze id to the TMDB id saved for it. */
    val savedTmdbIds = mutableMapOf<String, String>()
    var lastToggle: Pair<String, String>? = null

    var syncTopicsCallCount = 0
    val topicsEnabledCalls = mutableListOf<Boolean>()

    override suspend fun getSubscribedShows() = subscribedShowsResult

    override suspend fun getUpcomingEpisodes() = upcomingResult

    override suspend fun getSubscribedIds() = subscribedIdsResult

    override suspend fun isSubscribed(tvMazeId: String) = isSubscribedResult

    override suspend fun getSubscribedTmdbIds(from: LoadFrom): PekResult<Set<String>> {
        beforeSubscribedTmdbIds()
        return subscribedTmdbIdsResult
    }

    override suspend fun getIdsWithoutTmdbId() = idsWithoutTmdbIdResult

    override suspend fun saveTmdbId(tvMazeId: String, tmdbId: String): PekResult<Unit> {
        savedTmdbIds[tvMazeId] = tmdbId
        return PekResult.Success(Unit)
    }

    override suspend fun toggleSubscription(tvMazeId: String, tmdbId: String): PekResult<Boolean> {
        lastToggle = tvMazeId to tmdbId
        return toggleResult
    }

    override suspend fun syncTopicsWithFcm(): PekResult<Unit> {
        syncTopicsCallCount++
        return topicsResult
    }

    override suspend fun setTopicsEnabled(enabled: Boolean): PekResult<Unit> {
        topicsEnabledCalls += enabled
        return topicsResult
    }
}
