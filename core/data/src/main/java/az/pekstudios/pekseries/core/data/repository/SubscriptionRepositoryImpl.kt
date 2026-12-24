package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.data.NotSignedInException
import az.pekstudios.pekseries.core.data.mapper.toShow
import az.pekstudios.pekseries.core.data.mapper.toUpcomingShow
import az.pekstudios.pekseries.core.data.runCatchingData
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionRepositoryImpl @Inject constructor(
    private val tvMazeApi: TvMazeApi,
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val messaging: FirebaseMessaging,
) : SubscriptionRepository {

    override suspend fun getSubscribedIds(from: LoadFrom): PekResult<Set<String>> =
        withSubscriptions(from) { snapshot -> snapshot.map { it.id }.toSet() }

    override suspend fun getSubscribedShows(from: LoadFrom): PekResult<List<Show>> = withSubscriptions(from) { docs ->
        loadEach(docs) { id -> tvMazeApi.getShowById(id, from.cacheRule()).toShow(isSubscribed = true) }
    }

    override suspend fun getUpcomingEpisodes(from: LoadFrom): PekResult<List<Show>> = withSubscriptions(from) { docs ->
        val now = Instant.now()

        val shows = loadEach(docs) { id ->
            val show = tvMazeApi.getShowById(id, from.cacheRule())
            val next = tvMazeApi.getShowEpisodes(id, from.cacheRule()).firstOrNull { episode ->
                episode.airstamp?.let { Instant.parse(it).isAfter(now) } == true
            }

            next?.let {
                show.toUpcomingShow(
                    season = it.season,
                    number = it.number,
                    episodeName = it.name,
                    airstamp = Instant.parse(it.airstamp),
                )
            }
        }

        shows.filterNotNull().sortedBy { it.airTimeMs }
    }

    /**
     * One bad id must not fail the whole watchlist, so a show that cannot be loaded
     * is left out. If that is every show, something else is wrong and it throws.
     */
    private suspend fun <T> loadEach(docs: List<DocumentSnapshot>, load: suspend (id: String) -> T): List<T> {
        // Batched so a large watchlist does not trip TVMaze's rate limit.
        val results = docs.map { it.id }.chunked(REQUEST_CHUNK_SIZE).flatMap { chunk ->
            coroutineScope {
                chunk.map { id -> async { runCatching { load(id) } } }.awaitAll()
            }
        }
        if (results.none { it.isSuccess }) results.firstOrNull()?.getOrThrow()

        return results.filter { it.isSuccess }.map { it.getOrThrow() }
    }

    override suspend fun getSubscribedTmdbIds(from: LoadFrom): PekResult<Set<String>> =
        withSubscriptions(from) { docs -> docs.mapNotNull { it.getString(TMDB_ID) }.toSet() }

    override suspend fun getIdsWithoutTmdbId(): PekResult<Set<String>> =
        withSubscriptions { docs -> docs.filter { it.getString(TMDB_ID) == null }.map { it.id }.toSet() }

    override suspend fun saveTmdbId(tvMazeId: String, tmdbId: String): PekResult<Unit> = runCatchingData("saveTmdbId") {
        // Not set(): that would bring back a subscription removed in the meantime.
        subscriptionsOrThrow().document(tvMazeId).update(TMDB_ID, tmdbId).await()
    }

    override suspend fun isSubscribed(tvMazeId: String, from: LoadFrom): PekResult<Boolean> =
        runCatchingData("isSubscribed") {
            val document = subscriptionsOrThrow().document(tvMazeId)
            val request = when (from) {
                LoadFrom.Saved -> document.get(Source.CACHE)
                LoadFrom.Server -> document.get()
            }
            request.await().exists()
        }

    override suspend fun toggleSubscription(tvMazeId: String, tmdbId: String): PekResult<Boolean> =
        runCatchingData("toggleSubscription") {
            val document = subscriptionsOrThrow().document(tvMazeId)

            if (document.get().await().exists()) {
                document.delete().await()
                messaging.unsubscribeFromTopic(topicFor(tvMazeId)).await()
                false
            } else {
                document.set(
                    mapOf(
                        "showId" to tvMazeId,
                        TMDB_ID to tmdbId,
                        "addedAt" to System.currentTimeMillis(),
                    ),
                ).await()
                messaging.subscribeToTopic(topicFor(tvMazeId)).await()
                true
            }
        }

    override suspend fun syncTopicsWithFcm(): PekResult<Unit> = setTopicsEnabled(enabled = true)

    /**
     * FCM topic subscriptions live on the install, not the account, so they have
     * to be re-applied after a login and can be dropped wholesale when the user
     * turns notifications off.
     */
    override suspend fun setTopicsEnabled(enabled: Boolean): PekResult<Unit> = runCatchingData("setTopicsEnabled") {
        val ids = subscriptionsOrThrow().get().await().map { it.id }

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

    private fun topicFor(tvMazeId: String) = "$TOPIC_PREFIX$tvMazeId"

    private companion object {
        const val USERS = "users"
        const val SUBSCRIPTIONS = "subscriptions"
        const val TMDB_ID = "tmdbId"
        const val TOPIC_PREFIX = "show_"
        const val REQUEST_CHUNK_SIZE = 5
    }
}
