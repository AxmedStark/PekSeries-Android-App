package az.pekstudios.pekseries.core.work

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer
import javax.inject.Inject
import javax.inject.Provider

/** Gives the workers what they need. WorkManager alone can only create those that need nothing. */
class PekWorkerFactory @Inject constructor(private val topicSynchronizer: Provider<TopicSynchronizer>) :
    WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? = when (workerClassName) {
        TopicSyncWorker::class.java.name -> TopicSyncWorker(appContext, workerParameters, topicSynchronizer.get())
        else -> null
    }
}
