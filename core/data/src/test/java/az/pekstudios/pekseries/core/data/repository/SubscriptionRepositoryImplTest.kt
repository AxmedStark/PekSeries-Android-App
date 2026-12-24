package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import com.google.android.gms.tasks.Tasks
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessaging
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SubscriptionRepositoryImplTest {

    private val subscriptions = mockk<CollectionReference>()
    private val firestore = mockk<FirebaseFirestore> {
        every { collection("users").document("me").collection("subscriptions") } returns subscriptions
    }
    private val auth = mockk<FirebaseAuth> { every { currentUser?.uid } returns "me" }
    private val messaging = mockk<FirebaseMessaging> {
        every { subscribeToTopic(any()) } returns Tasks.forResult(null)
    }
    private val repository = SubscriptionRepositoryImpl(mockk(), firestore, auth, messaging)

    @Test
    fun `a new subscription stores both ids`() = runTest {
        val saved = slot<Any>()
        val document = givenDocument("10", exists = false)
        every { document.set(capture(saved)) } returns Tasks.forResult(null)

        assertThat(repository.toggleSubscription("10", "1000")).isEqualTo(PekResult.Success(true))

        val fields = saved.captured as Map<*, *>
        assertThat(fields["showId"]).isEqualTo("10")
        assertThat(fields["tmdbId"]).isEqualTo("1000")
    }

    @Test
    fun `subscriptions are split into those with and without a TMDB id`() = runTest {
        givenSaved("10" to "1000", "20" to null)

        assertThat(repository.getSubscribedTmdbIds(LoadFrom.Server)).isEqualTo(PekResult.Success(setOf("1000")))
        assertThat(repository.getIdsWithoutTmdbId()).isEqualTo(PekResult.Success(setOf("20")))
    }

    /** Asking the server here would hold back the saved shows. */
    @Test
    fun `saved TMDB ids are read without asking the server`() = runTest {
        givenSaved("10" to "1000")
        val fromServer = subscriptions.get()
        every { subscriptions.get(Source.CACHE) } returns fromServer
        every { subscriptions.get() } throws AssertionError("asked the server")

        assertThat(repository.getSubscribedTmdbIds(LoadFrom.Saved)).isEqualTo(PekResult.Success(setOf("1000")))
    }

    /** `set` would bring back a subscription removed while the id was looked up. */
    @Test
    fun `saving a TMDB id only ever updates an existing subscription`() = runTest {
        val document = givenDocument("10", exists = true)
        every { document.update("tmdbId", "1000") } returns Tasks.forResult(null)

        assertThat(repository.saveTmdbId("10", "1000")).isEqualTo(PekResult.Success(Unit))

        verify(exactly = 1) { document.update("tmdbId", "1000") }
        verify(exactly = 0) { document.set(any()) }
    }

    private fun givenDocument(id: String, exists: Boolean): DocumentReference {
        val snapshot = mockk<DocumentSnapshot> { every { exists() } returns exists }
        val document = mockk<DocumentReference> { every { get() } returns Tasks.forResult(snapshot) }
        every { subscriptions.document(id) } returns document
        return document
    }

    private fun givenSaved(vararg ids: Pair<String, String?>) {
        val documents = ids.map { (tvMazeId, tmdbId) ->
            mockk<DocumentSnapshot> {
                every { id } returns tvMazeId
                every { getString("tmdbId") } returns tmdbId
            }
        }
        val snapshot = mockk<QuerySnapshot> { every { this@mockk.documents } returns documents }
        every { subscriptions.get() } returns Tasks.forResult(snapshot)
    }
}
