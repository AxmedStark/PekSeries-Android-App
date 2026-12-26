package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.TvMazeId
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.common.truth.Truth.assertThat
import com.google.firebase.messaging.FirebaseMessaging
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class FcmTopicSynchronizerTest {

    private val auth = FakeAuthRepository()
    private val subscriptions = FakeSubscriptionRepository()
    private val messaging = mockk<FirebaseMessaging>()
    private val synchronizer = FcmTopicSynchronizer(auth, subscriptions, messaging)

    @Test
    fun `reconcile re-subscribes every topic for a signed-in user`() = runTest {
        auth.setSignedIn(true)

        assertThat(synchronizer.reconcile()).isEqualTo(PekResult.Success(Unit))

        assertThat(subscriptions.syncTopicsCallCount).isEqualTo(1)
    }

    /** A failure would be tried again and again until somebody signs in. */
    @Test
    fun `there is nothing to do while signed out`() = runTest {
        auth.setSignedIn(false)

        assertThat(synchronizer.reconcile()).isEqualTo(PekResult.Success(Unit))

        assertThat(subscriptions.syncTopicsCallCount).isEqualTo(0)
    }

    /** It was only logged before, so the phone stayed without notifications until the next start of the app. */
    @Test
    fun `a failure is returned, so that it can be tried again`() = runTest {
        auth.setSignedIn(true)
        subscriptions.topicsResult = PekResult.Failure(DataError.Network)

        assertThat(synchronizer.reconcile()).isEqualTo(PekResult.Failure(DataError.Network))
    }

    /** The phone may be offline, so waiting for the server or FCM would hold up signing out. */
    @Test
    fun `leaving ends the saved subscriptions' notifications without waiting for FCM`() = runTest {
        subscriptions.savedIdsResult = PekResult.Success(setOf(TvMazeId("10"), TvMazeId("20")))
        subscriptions.subscribedIdsResult = PekResult.Failure(DataError.Network)
        every { messaging.unsubscribeFromTopic(any()) } returns TaskCompletionSource<Void>().task

        synchronizer.leave()

        verify(exactly = 1) { messaging.unsubscribeFromTopic("show_10") }
        verify(exactly = 1) { messaging.unsubscribeFromTopic("show_20") }
    }

    @Test
    fun `leaving without a readable list does not throw`() = runTest {
        subscriptions.savedIdsResult = PekResult.Failure(DataError.Unknown())

        synchronizer.leave()

        verify(exactly = 0) { messaging.unsubscribeFromTopic(any()) }
    }
}
