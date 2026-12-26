package az.pekstudios.pekseries.core.work

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestDriver
import androidx.work.testing.WorkManagerTestInitHelper
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import az.pekstudios.pekseries.core.testing.repository.FakeTopicSynchronizer
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Without its topics a phone gets no notifications, and nothing on the screen says so. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class TopicSyncTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val auth = FakeAuthRepository()
    private val topics = FakeTopicSynchronizer()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val scheduler = TopicSyncScheduler(context, auth, scope)

    private val works: List<WorkInfo>
        get() = WorkManager.getInstance(context)
            .getWorkInfos(WorkQuery.fromStates(WorkInfo.State.entries))
            .get()
    private val phone: TestDriver get() = checkNotNull(WorkManagerTestInitHelper.getTestDriver(context))

    @Before
    fun setUp() = WorkManagerTestInitHelper.initializeTestWorkManager(
        context,
        Configuration.Builder()
            .setMinimumLoggingLevel(Log.ERROR)
            .setExecutor(SynchronousExecutor())
            .setTaskExecutor(SynchronousExecutor())
            .setWorkerFactory(PekWorkerFactory { topics })
            .build(),
    )

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `signing in brings the topics up to date as soon as there is internet`() {
        scheduler.start()
        assertThat(works).isEmpty()

        auth.setSignedIn(true)
        assertThat(topics.reconcileCallCount).isEqualTo(0)

        connect()
        assertThat(topics.reconcileCallCount).isEqualTo(1)
    }

    @Test
    fun `somebody who is signed in already gets their topics when the app starts`() {
        auth.setSignedIn(true)

        scheduler.start()
        connect()

        assertThat(topics.reconcileCallCount).isEqualTo(1)
    }

    @Test
    fun `it is tried until it works`() {
        auth.setSignedIn(true)
        topics.reconcileResult = PekResult.Failure(DataError.Network)
        scheduler.start()

        connect()
        assertThat(syncNow.state).isEqualTo(WorkInfo.State.ENQUEUED)
        assertThat(syncNow.runAttemptCount).isEqualTo(1)

        topics.reconcileResult = PekResult.Success(Unit)
        connect()
        assertThat(topics.reconcileCallCount).isEqualTo(2)
        assertThat(syncNow.state).isEqualTo(WorkInfo.State.SUCCEEDED)
    }

    /** Android starts the app for the next try, so a start must not make it begin again with short pauses. */
    @Test
    fun `starting the app leaves a waiting try alone`() {
        auth.setSignedIn(true)
        topics.reconcileResult = PekResult.Failure(DataError.Network)
        scheduler.start()
        connect()

        TopicSyncScheduler(context, auth, scope).start()

        assertThat(syncNow.runAttemptCount).isEqualTo(1)
    }

    /** The pauses grow to hours, and the new account may have other shows. */
    @Test
    fun `signing in again does not wait for an earlier try`() {
        auth.setSignedIn(true)
        topics.reconcileResult = PekResult.Failure(DataError.Network)
        scheduler.start()
        connect()

        auth.setSignedIn(false)
        auth.setSignedIn(true)

        assertThat(syncNow.runAttemptCount).isEqualTo(0)
    }

    /** A show added on another phone, for someone who does not open the app on this one. */
    @Test
    fun `it is repeated every day`() {
        auth.setSignedIn(true)
        scheduler.start()
        connect()
        val daily = works.single { it.periodicityInfo != null }
        assertThat(daily.periodicityInfo?.repeatIntervalMillis).isEqualTo(24 * 60 * 60 * 1000L)

        phone.setInitialDelayMet(daily.id)
        phone.setAllConstraintsMet(daily.id)
        phone.setPeriodDelayMet(daily.id)
        phone.setAllConstraintsMet(daily.id)

        assertThat(topics.reconcileCallCount).isEqualTo(3)
    }

    /** Android may end the process as soon as the service has returned. */
    @Test
    fun `a new token is not forgotten when the process ends`() {
        val service = Robolectric.buildService(PekFirebaseMessagingService::class.java).get()
        service.topicSync = scheduler

        service.onNewToken("new")

        assertThat(works).hasSize(1)
        connect()
        assertThat(topics.reconcileCallCount).isEqualTo(1)
    }

    private val syncNow: WorkInfo get() = works.single { it.periodicityInfo == null }

    private fun connect() = phone.setAllConstraintsMet(syncNow.id)
}
