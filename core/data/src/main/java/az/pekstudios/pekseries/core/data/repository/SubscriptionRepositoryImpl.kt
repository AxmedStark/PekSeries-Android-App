package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.data.NotSignedInException
import az.pekstudios.pekseries.core.data.mapper.airsAt
import az.pekstudios.pekseries.core.data.mapper.toShow
import az.pekstudios.pekseries.core.data.mapper.toUpcomingShow
import az.pekstudios.pekseries.core.data.runCatchingData
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.net.SocketTimeoutException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

@Singleton
class SubscriptionRepositoryImpl @Inject constructor(
    private val tvMazeApi: TvMazeApi,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val messaging: FirebaseMessaging,
) : SubscriptionRepository {

    private val _changes =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val changes: Flow<Unit> = _changes.asSharedFlow()

    override suspend fun getSubscribedIds(from: LoadFrom): PekResult<Set<TvMazeId>> =
        withSubscriptions(from) { docs -> docs.map { it.tvMazeId }.toSet() }

    override suspend fun getSubscribedShows(from: LoadFrom): PekResult<List<Show>> = withSubscriptions(from) { docs ->
        loadEach(docs) { id -> tvMazeApi.getShowById(id.value, from.cacheRule()).toShow(isSubscribed = true) }
    }

    override suspend fun getUpcomingEpisodes(from: LoadFrom): PekResult<List<Show>> = withSubscriptions(from) { docs ->
        val now = Instant.now()

        val shows = loadEach(docs) { id ->
            val show = tvMazeApi.getShowById(id.value, from.cacheRule())
            tvMazeApi.getShowEpisodes(id.value, from.cacheRule()).firstNotNullOfOrNull { episode ->
                episode.airsAt?.takeIf { it.isAfter(now) }?.let { show.toUpcomingShow(episode, airsAt = it) }
            }
        }

        shows.filterNotNull().sortedBy { it.nextEpisode?.airTimeMs }
    }

    /**
     * One bad id must not fail the whole watchlist, so a show that cannot be loaded
     * is left out. If that is every show, something else is wrong and it throws.
     */
    private suspend fun <T> loadEach(docs: List<DocumentSnapshot>, load: suspend (id: TvMazeId) -> T): List<T> {
        // Batched so a large watchlist does not trip TVMaze's rate limit.
        val results = docs.map { it.tvMazeId }.chunked(REQUEST_CHUNK_SIZE).flatMap { chunk ->
            coroutineScope {
                chunk.map { id -> async { runCatching { load(id) } } }.awaitAll()
            }
        }
        if (results.none { it.isSuccess }) results.firstOrNull()?.getOrThrow()

        return results.filter { it.isSuccess }.map { it.getOrThrow() }
    }

    override suspend fun getSubscribedTmdbIds(from: LoadFrom): PekResult<Set<TmdbId>> =
        withSubscriptions(from) { docs -> docs.mapNotNull { it.tmdbId }.toSet() }

    override suspend fun getIdsWithoutTmdbId(): PekResult<Set<TvMazeId>> =
        withSubscriptions { docs -> docs.filter { it.tmdbId == null }.map { it.tvMazeId }.toSet() }

    override suspend fun saveTmdbId(tvMazeId: TvMazeId, tmdbId: TmdbId): PekResult<Unit> =
        runCatchingData("saveTmdbId") {
            // Not set(): that would bring back a subscription removed in the meantime.
            subscriptionsOrThrow().document(tvMazeId.value).update(TMDB_ID, tmdbId.value).await()
        }

    override suspend fun isSubscribed(tvMazeId: TvMazeId, from: LoadFrom): PekResult<Boolean> =
        runCatchingData("isSubscribed") {
            val document = subscriptionsOrThrow().document(tvMazeId.value)
            val request = when (from) {
                LoadFrom.Saved -> document.get(Source.CACHE)
                LoadFrom.Server -> document.get()
            }
            request.await().exists()
        }

    override suspend fun toggleSubscription(tvMazeId: TvMazeId, tmdbId: TmdbId): PekResult<Boolean> =
        runCatchingData("toggleSubscription") {
            val document = subscriptionsOrThrow().document(tvMazeId.value)

            if (document.get().await().exists()) {
                document.delete().awaitAndAnnounce()
                messaging.unsubscribeFromTopic(topicFor(tvMazeId)).await()
                false
            } else {
                document.set(
                    mapOf(
                        "showId" to tvMazeId.value,
                        TMDB_ID to tmdbId.value,
                        "addedAt" to System.currentTimeMillis(),
                    ),
                ).awaitAndAnnounce()
                messaging.subscribeToTopic(topicFor(tvMazeId)).await()
                true
            }
        }

    /**
     * Firestore keeps the change even if nobody waits for the server any more, because the
     * user has left the screen. So it is announced in that case too.
     */
    private suspend fun Task<Void>.awaitAndAnnounce() {
        try {
            await()
        } finally {
            _changes.tryEmit(Unit)
        }
    }

    override suspend fun syncTopicsWithFcm(): PekResult<Unit> = setTopicsEnabled(enabled = true)

    /**
     * FCM topic subscriptions live on the install, not the account, so they have
     * to be re-applied after a login and can be dropped wholesale when the user
     * turns notifications off.
     */
    override suspend fun setTopicsEnabled(enabled: Boolean): PekResult<Unit> = runCatchingData("setTopicsEnabled") {
        val ids = subscriptionsOrThrow().get().await().map { it.tvMazeId }

        coroutineScope {
            ids.map { id ->
                async {
                    val topic = topicFor(id)
                    if (enabled) {
                        messaging.subscribeToTopic(topic).await()
                    } else {
                        messaging.unsubscribeFromTopic(topic).await()
                    }
                }
            }.awaitAll()
        }
    }

    override suspend fun leaveTopics(): PekResult<Unit> = runCatchingData("leaveTopics") {
        leaveTopicsOf(subscriptionsOrThrow().get(Source.CACHE).await().documents)
    }

    override suspend fun deleteAll(): PekResult<Unit> = runCatchingData("deleteAll") {
        // From the server, because this phone may not know yet about a show added on another one.
        val documents = withTimeoutOrNull(SERVER_TIMEOUT) {
            subscriptionsOrThrow().get(Source.SERVER).await().documents
        } ?: throw SocketTimeoutException()

        val batch = firestore.batch()
        documents.forEach { batch.delete(it.reference) }
        val deletion = batch.commit()

        val isDone = withTimeoutOrNull(SERVER_TIMEOUT) {
            deletion.awaitAndAnnounce()
            // An earlier attempt may have timed out, and what it left cannot be sent without the account.
            firestore.waitForPendingWrites().await()
            true
        }

        // Also after a timeout, because Firestore still deletes them as soon as the server answers.
        leaveTopicsOf(documents)
        if (isDone == null) throw SocketTimeoutException()
    }

    /** Does not wait: FCM keeps the requests and repeats them until the phone is online. */
    private fun leaveTopicsOf(documents: List<DocumentSnapshot>) {
        documents.forEach { messaging.unsubscribeFromTopic(topicFor(it.tvMazeId)) }
    }

    private fun subscriptionsOrThrow() =
        firestore.collection(USERS).document(currentUserIdOrThrow()).collection(SUBSCRIPTIONS)

    private fun currentUserIdOrThrow(): String = auth.currentUser?.uid ?: throw NotSignedInException()

    /**
     * Shared shape for the "read the user's subscriptions" calls. Signing out is
     * reported as [DataError.Unauthenticated] rather than an empty list, so the
     * UI can prompt for login instead of claiming the watchlist is empty.
     */
    private suspend inline fun <T> withSubscriptions(
        from: LoadFrom = LoadFrom.Server,
        crossinline transform: suspend (List<com.google.firebase.firestore.DocumentSnapshot>) -> T,
    ): PekResult<T> = runCatchingData("subscriptions") {
        val request = when (from) {
            LoadFrom.Saved -> subscriptionsOrThrow().get(Source.CACHE)
            LoadFrom.Server -> subscriptionsOrThrow().get()
        }
        transform(request.await().documents)
    }

    private val DocumentSnapshot.tvMazeId: TvMazeId get() = TvMazeId(id)

    private val DocumentSnapshot.tmdbId: TmdbId? get() = getString(TMDB_ID)?.let(::TmdbId)

    private fun topicFor(tvMazeId: TvMazeId) = TOPIC_PREFIX + tvMazeId.value

    private companion object {
        const val USERS = "users"
        const val SUBSCRIPTIONS = "subscriptions"
        const val TMDB_ID = "tmdbId"
        const val TOPIC_PREFIX = "show_"
        const val REQUEST_CHUNK_SIZE = 5

        /** Offline, Firestore waits for the internet instead of failing. */
        val SERVER_TIMEOUT = 15.seconds
    }
}
