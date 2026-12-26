package az.pekstudios.pekseries.core.domain.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import kotlinx.coroutines.flow.Flow

/**
 * The signed-in user's subscriptions, stored in Firestore and mirrored to FCM
 * topics so the Cloud Function can fan out new-episode pushes.
 */
interface SubscriptionRepository {

    /** Emits after a subscription was added or removed, so a list of them knows when it is old. */
    val changes: Flow<Unit>

    /** Fails only if none of the shows could be loaded. */
    suspend fun getSubscribedShows(from: LoadFrom): PekResult<List<Show>>

    /** Subscribed shows that have an episode airing in the future, soonest first. */
    suspend fun getUpcomingEpisodes(from: LoadFrom): PekResult<List<Show>>

    suspend fun getSubscribedIds(from: LoadFrom): PekResult<Set<TvMazeId>>

    /** From [LoadFrom.Saved] it fails if the phone does not know the answer. */
    suspend fun isSubscribed(tvMazeId: TvMazeId, from: LoadFrom): PekResult<Boolean>

    /**
     * The TMDB ids of the subscribed shows. A subscription saved before the app
     * stored this id is missing here until [SubscriptionBackfill] adds it.
     */
    suspend fun getSubscribedTmdbIds(from: LoadFrom): PekResult<Set<TmdbId>>

    /** The subscriptions that have no TMDB id stored yet. */
    suspend fun getIdsWithoutTmdbId(): PekResult<Set<TvMazeId>>

    /** Fails with [DataError.NotFound] if the show is no longer subscribed to. */
    suspend fun saveTmdbId(tvMazeId: TvMazeId, tmdbId: TmdbId): PekResult<Unit>

    /** @return the new subscription state. */
    suspend fun toggleSubscription(tvMazeId: TvMazeId, tmdbId: TmdbId): PekResult<Boolean>

    /** Re-subscribes FCM topics after a login, since topics are per-install. */
    suspend fun syncTopicsWithFcm(): PekResult<Unit>

    /**
     * Subscribes to or unsubscribes from every topic at once, backing the
     * profile screen's push toggle.
     */
    suspend fun setTopicsEnabled(enabled: Boolean): PekResult<Unit>

    /**
     * Ends the notifications of this account on this phone, for when it signs out.
     * Works offline: FCM keeps the requests and sends them when the phone is online.
     */
    suspend fun leaveTopics(): PekResult<Unit>

    /** Removes every subscription together with its notifications. Needs internet. */
    suspend fun deleteAll(): PekResult<Unit>
}
