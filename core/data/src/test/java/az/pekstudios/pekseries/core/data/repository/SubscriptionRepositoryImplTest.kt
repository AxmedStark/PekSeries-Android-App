package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.model.Show
import az.pekstudios.pekseries.core.model.TmdbId
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.network.CacheRule
import az.pekstudios.pekseries.core.network.remote.TvMazeApi
import az.pekstudios.pekseries.core.network.remote.TvMazeShowDto
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.gms.tasks.Tasks
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QueryDocumentSnapshot
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.messaging.FirebaseMessaging
import io.mockk.coEvery
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionRepositoryImplTest {

    private val subscriptions = mockk<CollectionReference>()
    private val firestore = mockk<FirebaseFirestore> {
        every { collection("users").document("me").collection("subscriptions") } returns subscriptions
    }
    private val auth = mockk<FirebaseAuth> { every { currentUser?.uid } returns "me" }
    private val tvMazeApi = mockk<TvMazeApi>()
    private val messaging = mockk<FirebaseMessaging> {
        every { subscribeToTopic(any()) } returns Tasks.forResult(null)
        every { unsubscribeFromTopic(any()) } returns Tasks.forResult(null)
    }
    private val repository = SubscriptionRepositoryImpl(tvMazeApi, firestore, auth, messaging)

    @Test
    fun `a new subscription stores both ids`() = runTest {
        val saved = slot<Any>()
        val document = givenDocument("10", exists = false)
        every { document.set(capture(saved)) } returns Tasks.forResult(null)

        assertThat(add("10")).isEqualTo(PekResult.Success(Unit))

        val fields = saved.captured as Map<*, *>
        assertThat(fields["showId"]).isEqualTo("10")
        assertThat(fields["tmdbId"]).isEqualTo("1000")
    }

    /** The push job sends to these names, so another name would silently end the notifications. */
    @Test
    fun `a push topic is named after the bare TVMaze id`() = runTest {
        val document = givenDocument("10", exists = false)
        every { document.set(any()) } returns Tasks.forResult(null)
        givenOnServer("20")

        assertThat(add("10")).isEqualTo(PekResult.Success(Unit))
        assertThat(repository.syncTopics()).isEqualTo(PekResult.Success(Unit))

        verifyOrder {
            messaging.subscribeToTopic("show_10")
            messaging.subscribeToTopic("show_20")
        }
    }

    /** Offline, Firestore answers with an empty list on a new phone, and that looked like a success. */
    @Test
    fun `topics are not up to date if the server did not answer`() = runTest {
        givenOnServer("10")
        every { subscriptions.get(Source.SERVER) } returns TaskCompletionSource<QuerySnapshot>().task

        assertThat(repository.syncTopics()).isEqualTo(PekResult.Failure(DataError.Network))
    }

    /** FCM repeats a request for hours before it gives up. */
    @Test
    fun `topics are not up to date if FCM did not confirm all of them`() = runTest {
        givenOnServer("10", "20")
        every { messaging.subscribeToTopic("show_20") } returns TaskCompletionSource<Void>().task

        assertThat(repository.syncTopics()).isEqualTo(PekResult.Failure(DataError.Network))
    }

    /** FCM takes one request at a time. */
    @Test
    fun `a long list has enough time`() = runTest {
        givenOnServer(*Array(200) { "$it" })
        val confirmations = mutableListOf<TaskCompletionSource<Void>>()
        every { messaging.subscribeToTopic(any()) } answers {
            TaskCompletionSource<Void>().also { confirmations += it }.task
        }
        backgroundScope.launch {
            delay(1.minutes)
            confirmations.forEach { it.setResult(null) }
        }

        assertThat(repository.syncTopics()).isEqualTo(PekResult.Success(Unit))
        assertThat(confirmations).hasSize(200)
    }

    @Test
    fun `adding and removing a subscription are announced`() = runTest(UnconfinedTestDispatcher()) {
        val changes = countChanges()

        val added = givenDocument("10", exists = false)
        every { added.set(any()) } returns Tasks.forResult(null)
        add("10")
        assertThat(changes()).isEqualTo(1)

        val removed = givenDocument("10", exists = true)
        every { removed.delete() } returns Tasks.forResult(null)
        remove("10")
        assertThat(changes()).isEqualTo(2)
    }

    /** Offline the server does not answer, but Firestore already has the change, so the lists are old. */
    @Test
    fun `a change is announced before the server answers`() = runTest(UnconfinedTestDispatcher()) {
        val changes = countChanges()
        val document = givenDocument("10", exists = false)
        every { document.set(any()) } returns TaskCompletionSource<Void>().task

        backgroundScope.launch { add("10") }

        assertThat(changes()).isEqualTo(1)
    }

    /** The lists have shown it in the meantime. */
    @Test
    fun `a change that the server refuses is announced again`() = runTest(UnconfinedTestDispatcher()) {
        val changes = countChanges()
        val document = givenDocument("10", exists = false)
        every { document.set(any()) } returns Tasks.forException(IOException("refused"))

        assertThat(add("10")).isEqualTo(PekResult.Failure(DataError.Network))

        assertThat(changes()).isEqualTo(2)
    }

    /** Added on another phone, and this one does not know it yet. */
    @Test
    fun `adding a show that is already added keeps it`() = runTest {
        val document = givenDocument("10", exists = true)
        every { document.delete() } returns Tasks.forResult(null)

        assertThat(add("10")).isEqualTo(PekResult.Success(Unit))

        verify(exactly = 0) { document.delete() }
        verify(exactly = 1) { messaging.subscribeToTopic("show_10") }
    }

    @Test
    fun `removing a show that is already removed does not bring it back`() = runTest {
        val document = givenDocument("10", exists = false)
        every { document.set(any()) } returns Tasks.forResult(null)

        assertThat(remove("10")).isEqualTo(PekResult.Success(Unit))

        verify(exactly = 0) { document.set(any()) }
        verify(exactly = 1) { messaging.unsubscribeFromTopic("show_10") }
    }

    @Test
    fun `subscriptions are split into those with and without a TMDB id`() = runTest {
        givenSaved("10" to "1000", "20" to null)

        assertThat(repository.getSubscribedTmdbIds(LoadFrom.Server)).isEqualTo(PekResult.Success(setOf(TmdbId("1000"))))
        assertThat(repository.getIdsWithoutTmdbId()).isEqualTo(PekResult.Success(setOf(TvMazeId("20"))))
    }

    /** Asking the server here would hold back the saved shows. */
    @Test
    fun `saved TMDB ids are read without asking the server`() = runTest {
        givenSaved("10" to "1000")
        val fromServer = subscriptions.get()
        every { subscriptions.get(Source.CACHE) } returns fromServer
        every { subscriptions.get() } throws AssertionError("asked the server")

        assertThat(repository.getSubscribedTmdbIds(LoadFrom.Saved)).isEqualTo(PekResult.Success(setOf(TmdbId("1000"))))
    }

    /** [tvMazeApi] has no stubs, so loading the shows themselves would fail this test. */
    @Test
    fun `saved ids are read without asking the server`() = runTest {
        givenSaved("10" to null)
        val documents = subscriptions.get()
        every { subscriptions.get(Source.CACHE) } returns documents
        every { subscriptions.get() } throws AssertionError("asked the server")

        assertThat(repository.getSubscribedIds(LoadFrom.Saved)).isEqualTo(PekResult.Success(setOf(TvMazeId("10"))))
    }

    /** Without internet every show fails, and an empty list would say "No subscriptions yet". */
    @Test
    fun `it is a failure, not an empty list, if no show can be loaded`() = runTest {
        givenSaved("10" to null, "20" to null)
        coEvery { tvMazeApi.getShowById(any(), any()) } throws IOException()

        assertThat(repository.getSubscribedShows(LoadFrom.Server)).isEqualTo(PekResult.Failure(DataError.Network))
        assertThat(repository.getUpcomingEpisodes(LoadFrom.Server)).isEqualTo(PekResult.Failure(DataError.Network))
    }

    @Test
    fun `one show that cannot be loaded does not hide the others`() = runTest {
        givenSaved("10" to null, "20" to null)
        coEvery { tvMazeApi.getShowById("10", any()) } throws IOException()
        coEvery { tvMazeApi.getShowById("20", any()) } returns show(20)

        val shows = (repository.getSubscribedShows(LoadFrom.Server) as PekResult.Success).data

        assertThat(shows.map { it.id }).containsExactly(TvMazeId("20"))
    }

    @Test
    fun `no upcoming episodes is an empty list, not a failure`() = runTest {
        givenSaved("10" to null)
        coEvery { tvMazeApi.getShowById("10", any()) } returns show(10)
        coEvery { tvMazeApi.getShowEpisodes("10", any()) } returns emptyList()

        assertThat(repository.getUpcomingEpisodes(LoadFrom.Server)).isEqualTo(PekResult.Success(emptyList<Show>()))
    }

    @Test
    fun `shows are read from the phone or asked for, as requested`() = runTest {
        givenSaved("10" to null)
        val documents = subscriptions.get()
        every { subscriptions.get(Source.CACHE) } returns documents
        coEvery { tvMazeApi.getShowById("10", any()) } returns show(10)
        coEvery { tvMazeApi.getShowEpisodes("10", any()) } returns emptyList()

        repository.getUpcomingEpisodes(LoadFrom.Saved)
        repository.getUpcomingEpisodes(LoadFrom.Server)

        coVerifyOrder {
            tvMazeApi.getShowById("10", CacheRule.SAVED_ONLY)
            tvMazeApi.getShowEpisodes("10", CacheRule.SAVED_ONLY)
            tvMazeApi.getShowById("10", CacheRule.ASK_SERVER)
            tvMazeApi.getShowEpisodes("10", CacheRule.ASK_SERVER)
        }
    }

    /** `set` would bring back a subscription removed while the id was looked up. */
    @Test
    fun `saving a TMDB id only ever updates an existing subscription`() = runTest {
        val document = givenDocument("10", exists = true)
        every { document.update("tmdbId", "1000") } returns Tasks.forResult(null)

        assertThat(repository.saveTmdbId(TvMazeId("10"), TmdbId("1000"))).isEqualTo(PekResult.Success(Unit))

        verify(exactly = 1) { document.update("tmdbId", "1000") }
        verify(exactly = 0) { document.set(any()) }
    }

    @Test
    fun `whether a show is subscribed to is read from the phone if asked so`() = runTest {
        val document = givenDocument("10", exists = true)
        val fromServer = document.get()
        every { document.get(Source.CACHE) } returns fromServer
        every { document.get() } throws AssertionError("asked the server")

        assertThat(repository.isSubscribed(TvMazeId("10"), LoadFrom.Saved)).isEqualTo(PekResult.Success(true))
    }

    /** `false` would offer to add a show that may already be added. */
    @Test
    fun `it is a failure if the phone does not know whether a show is subscribed to`() = runTest {
        val document = givenDocument("10", exists = true)
        every { document.get(Source.CACHE) } returns Tasks.forException(IOException("not saved"))

        assertThat(
            repository.isSubscribed(TvMazeId("10"), LoadFrom.Saved),
        ).isEqualTo(PekResult.Failure(DataError.Network))
    }

    @Test
    fun `deleting everything removes the subscriptions and then their notifications`() = runTest {
        val deleted = mutableListOf<DocumentReference>()
        val batch = givenBatch()
        every { batch.delete(capture(deleted)) } returns batch
        givenOnServer("10", "20")

        assertThat(repository.deleteAll()).isEqualTo(PekResult.Success(Unit))

        assertThat(deleted.map { it.id }).containsExactly("10", "20")
        verifyOrder {
            batch.commit()
            messaging.unsubscribeFromTopic("show_10")
            messaging.unsubscribeFromTopic("show_20")
        }
    }

    @Test
    fun `deleting everything is announced`() = runTest(UnconfinedTestDispatcher()) {
        val changes = countChanges()
        givenBatch()
        givenOnServer("10")

        repository.deleteAll()

        assertThat(changes()).isEqualTo(1)
    }

    /** The user stays signed in then, so the notifications have to go on. */
    @Test
    fun `subscriptions that could not be deleted keep their notifications`() = runTest {
        val batch = givenBatch()
        every { batch.commit() } returns Tasks.forException(IOException("offline"))
        givenOnServer("10")

        assertThat(repository.deleteAll()).isEqualTo(PekResult.Failure(DataError.Network))

        verify(exactly = 0) { messaging.unsubscribeFromTopic(any()) }
    }

    /** Offline, Firestore waits for the internet instead of failing. */
    @Test
    fun `deleting everything gives up if the server does not answer`() = runTest {
        val batch = givenBatch()
        every { batch.commit() } returns TaskCompletionSource<Void>().task
        givenOnServer("10")

        assertThat(repository.deleteAll()).isEqualTo(PekResult.Failure(DataError.Network))
    }

    /** Firestore still deletes them later, and a second try does not find them any more. */
    @Test
    fun `subscriptions that are deleted later lose their notifications now`() = runTest {
        val batch = givenBatch()
        every { batch.commit() } returns TaskCompletionSource<Void>().task
        givenOnServer("10")

        repository.deleteAll()

        verify(exactly = 1) { messaging.unsubscribeFromTopic("show_10") }
    }

    /** Firestore still has to send the changes of an attempt that gave up, and nobody may after the account is gone. */
    @Test
    fun `deleting everything waits for the changes of an earlier attempt`() = runTest {
        givenBatch()
        givenOnServer()
        every { firestore.waitForPendingWrites() } returns TaskCompletionSource<Void>().task

        assertThat(repository.deleteAll()).isEqualTo(PekResult.Failure(DataError.Network))
    }

    private suspend fun add(id: String) = repository.setSubscribed(TvMazeId(id), TmdbId("1000"), subscribed = true)

    private suspend fun remove(id: String) = repository.setSubscribed(TvMazeId(id), TmdbId("1000"), subscribed = false)

    private fun givenBatch(): WriteBatch {
        val batch = mockk<WriteBatch> {
            every { delete(any()) } returns this
            every { commit() } returns Tasks.forResult(null)
        }
        every { firestore.batch() } returns batch
        every { firestore.waitForPendingWrites() } returns Tasks.forResult(null)
        return batch
    }

    /** The list on the phone can miss a show that was added on another one. */
    private fun givenOnServer(vararg ids: String) {
        givenSaved(*ids.map { it to null }.toTypedArray())
        val answer = subscriptions.get()
        every { subscriptions.get(Source.SERVER) } returns answer
        every { subscriptions.get() } throws AssertionError("may answer from the phone")
    }

    private fun TestScope.countChanges(): () -> Int {
        var count = 0
        backgroundScope.launch { repository.changes.collect { count++ } }
        return { count }
    }

    private fun givenDocument(id: String, exists: Boolean): DocumentReference {
        val snapshot = mockk<DocumentSnapshot> { every { exists() } returns exists }
        val document = mockk<DocumentReference> { every { get() } returns Tasks.forResult(snapshot) }
        every { subscriptions.document(id) } returns document
        return document
    }

    private fun show(id: Int) = TvMazeShowDto(id = id, name = "Show $id", image = null)

    private fun givenSaved(vararg ids: Pair<String, String?>) {
        val documents = ids.map { (tvMazeId, tmdbId) ->
            mockk<QueryDocumentSnapshot> {
                every { id } returns tvMazeId
                every { reference } returns mockk { every { id } returns tvMazeId }
                every { getString("tmdbId") } returns tmdbId
            }
        }
        val snapshot = mockk<QuerySnapshot> {
            every { this@mockk.documents } returns documents
            every { iterator() } answers { documents.toMutableList().iterator() }
        }
        every { subscriptions.get() } returns Tasks.forResult(snapshot)
    }
}
