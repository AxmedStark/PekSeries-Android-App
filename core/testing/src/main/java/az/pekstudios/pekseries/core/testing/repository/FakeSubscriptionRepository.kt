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

    /** Emits after a change that succeeded. */
    override val changes = MutableSharedFlow<Unit>()

    /** Answer [LoadFrom.Saved] requests. By default nothing is saved. */
    var savedShowsResult: PekResult<List<Show>> = PekResult.Failure(DataError.Server)
    var savedUpcomingResult: PekResult<List<Show>> = PekResult.Failure(DataError.Server)

    var savedIdsResult: PekResult<Set<TvMazeId>> = PekResult.Failure(DataError.Server)
    var savedIsSubscribedResult: PekResult<Boolean> = PekResult.Failure(DataError.Network)

    /** Runs before a show is added or removed; suspend in it to simulate a slow response. */
    var beforeSetSubscribed: suspend () -> Unit = {}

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
    var setSubscribedResult: PekResult<Unit> = PekResult.Success(Unit)
    var topicsResult: PekResult<Unit> = PekResult.Success(Unit)

    /** Runs before the TMDB ids are answered; suspend in it to simulate a slow response. */
    var beforeSubscribedTmdbIds: suspend () -> Unit = {}

    val savedTmdbIds = mutableMapOf<TvMazeId, TmdbId>()
    val setSubscribedCalls = mutableListOf<SetSubscribedCall>()

    /** Runs before the subscriptions are deleted; suspend in it to simulate a slow response. */
    var beforeDeleteAll: suspend () -> Unit = {}

    var deleteAllResult: PekResult<Unit> = PekResult.Success(Unit)
    var deleteAllCallCount = 0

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

    override suspend fun setSubscribed(tvMazeId: TvMazeId, tmdbId: TmdbId, subscribed: Boolean): PekResult<Unit> {
        setSubscribedCalls += SetSubscribedCall(tvMazeId, tmdbId, subscribed)
        beforeSetSubscribed()
        if (setSubscribedResult is PekResult.Success) changes.emit(Unit)
        return setSubscribedResult
    }

    override suspend fun setTopicsEnabled(enabled: Boolean): PekResult<Unit> {
        topicsEnabledCalls += enabled
        return topicsResult
    }

    override suspend fun deleteAll(): PekResult<Unit> {
        beforeDeleteAll()
        deleteAllCallCount++
        return deleteAllResult
    }

    data class SetSubscribedCall(val tvMazeId: TvMazeId, val tmdbId: TmdbId, val subscribed: Boolean)
}
