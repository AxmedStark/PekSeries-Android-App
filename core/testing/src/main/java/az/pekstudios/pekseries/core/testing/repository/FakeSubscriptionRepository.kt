package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeSubscriptionRepository : SubscriptionRepository {

    /** Emits after a toggle that succeeded, like the real one. */
    override val changes = MutableSharedFlow<Unit>()

    /** Answer [LoadFrom.Saved] requests. By default nothing is saved. */
    var savedShowsResult: PekResult<List<Show>> = PekResult.Failure(DataError.Server)
    var savedUpcomingResult: PekResult<List<Show>> = PekResult.Failure(DataError.Server)

    var savedIdsResult: PekResult<Set<TvMazeId>> = PekResult.Failure(DataError.Server)
    var savedIsSubscribedResult: PekResult<Boolean> = PekResult.Failure(DataError.Network)

    /** Runs before a toggle; suspend in it to simulate a slow response. */
    var beforeToggle: suspend () -> Unit = {}

    /** Runs before the server answers with the subscribed ids. */
    var beforeSubscribedIds: suspend () -> Unit = {}

    /** Runs before the server answers with the subscribed shows. */
    var beforeSubscribedShows: suspend () -> Unit = {}

    var subscribedShowsResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var upcomingResult: PekResult<List<Show>> = PekResult.Success(emptyList())
    var subscribedIdsResult: PekResult<Set<TvMazeId>> = PekResult.Success(emptySet())
    var subscribedTmdbIdsResult: PekResult<Set<TmdbId>> = PekResult.Success(emptySet())
    var idsWithoutTmdbIdResult: PekResult<Set<TvMazeId>> = PekResult.Success(emptySet())
    var isSubscribedResult: PekResult<Boolean> = PekResult.Success(false)
    var toggleResult: PekResult<Boolean> = PekResult.Success(true)
    var topicsResult: PekResult<Unit> = PekResult.Success(Unit)

    /** Runs before the TMDB ids are answered; suspend in it to simulate a slow response. */
    var beforeSubscribedTmdbIds: suspend () -> Unit = {}

    val savedTmdbIds = mutableMapOf<TvMazeId, TmdbId>()
    var lastToggle: Pair<TvMazeId, TmdbId>? = null
    var toggleCount = 0

    /** Runs before the topics are left. */
    var beforeLeaveTopics: suspend () -> Unit = {}

    var leaveTopicsCallCount = 0

    /** Runs before the subscriptions are deleted; suspend in it to simulate a slow response. */
    var beforeDeleteAll: suspend () -> Unit = {}

    var deleteAllResult: PekResult<Unit> = PekResult.Success(Unit)
    var deleteAllCallCount = 0

    var syncTopicsCallCount = 0
    val topicsEnabledCalls = mutableListOf<Boolean>()

    override suspend fun getSubscribedShows(from: LoadFrom): PekResult<List<Show>> {
        if (from == LoadFrom.Saved) return savedShowsResult
        beforeSubscribedShows()
        return subscribedShowsResult
    }

    override suspend fun getUpcomingEpisodes(from: LoadFrom) =
        if (from == LoadFrom.Saved) savedUpcomingResult else upcomingResult

    override suspend fun getSubscribedIds(from: LoadFrom): PekResult<Set<TvMazeId>> {
        if (from == LoadFrom.Saved) return savedIdsResult
        beforeSubscribedIds()
        return subscribedIdsResult
    }

    override suspend fun isSubscribed(tvMazeId: TvMazeId, from: LoadFrom) =
        if (from == LoadFrom.Saved) savedIsSubscribedResult else isSubscribedResult

    override suspend fun getSubscribedTmdbIds(from: LoadFrom): PekResult<Set<TmdbId>> {
        beforeSubscribedTmdbIds()
        return subscribedTmdbIdsResult
    }

    override suspend fun getIdsWithoutTmdbId() = idsWithoutTmdbIdResult

    override suspend fun saveTmdbId(tvMazeId: TvMazeId, tmdbId: TmdbId): PekResult<Unit> {
        savedTmdbIds[tvMazeId] = tmdbId
        return PekResult.Success(Unit)
    }

    override suspend fun toggleSubscription(tvMazeId: TvMazeId, tmdbId: TmdbId): PekResult<Boolean> {
        lastToggle = tvMazeId to tmdbId
        toggleCount++
        beforeToggle()
        if (toggleResult is PekResult.Success) changes.emit(Unit)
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

    override suspend fun leaveTopics(): PekResult<Unit> {
        beforeLeaveTopics()
        leaveTopicsCallCount++
        return topicsResult
    }

    override suspend fun deleteAll(): PekResult<Unit> {
        beforeDeleteAll()
        deleteAllCallCount++
        return deleteAllResult
    }
}
