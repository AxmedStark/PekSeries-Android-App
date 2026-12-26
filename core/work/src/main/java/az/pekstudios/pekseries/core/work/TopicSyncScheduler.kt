package az.pekstudios.pekseries.core.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import az.pekstudios.pekseries.core.domain.di.ApplicationScope
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/**
 * Keeps this phone subscribed to the topics of the shows on the list. Without them no notification
 * arrives, and nothing on the screen says so.
 *
 * Android keeps the requests, so they survive the end of the process and a restart of the phone,
 * and a failed one is repeated until it works.
 */
class TopicSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val workManager get() = WorkManager.getInstance(context)

    private val whenOnline = Constraints(requiredNetworkType = NetworkType.CONNECTED)

    /** Once, when the app starts. From then on every sign-in brings the topics up to date. */
    fun start() {
        scope.launch {
            // Android may have started the app just to repeat a failed try. That one goes on.
            var ifOneIsWaiting = ExistingWorkPolicy.KEEP
            authRepository.isSignedIn.collect { isSignedIn ->
                if (isSignedIn) {
                    syncNow(ifOneIsWaiting)
                    syncEveryDay()
                }
                ifOneIsWaiting = ExistingWorkPolicy.REPLACE
            }
        }
    }

    /** Returns as soon as the request is saved, not when the topics are up to date. */
    suspend fun syncNow(ifOneIsWaiting: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE) {
        val request = OneTimeWorkRequestBuilder<TopicSyncWorker>().setConstraints(whenOnline).build()
        workManager.enqueueUniqueWork(SYNC_NOW, ifOneIsWaiting, request).await()
    }

    /** Finds the shows that were added on another phone while the app stays closed on this one. */
    private suspend fun syncEveryDay() {
        val request = PeriodicWorkRequestBuilder<TopicSyncWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.DAYS)
            .setConstraints(whenOnline)
            .build()
        workManager.enqueueUniquePeriodicWork(SYNC_EVERY_DAY, ExistingPeriodicWorkPolicy.KEEP, request).await()
    }

    private companion object {
        const val SYNC_NOW = "sync-topics"
        const val SYNC_EVERY_DAY = "sync-topics-daily"
    }
}
