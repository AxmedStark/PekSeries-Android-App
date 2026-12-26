package az.pekstudios.pekseries.core.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer

internal class TopicSyncWorker(
    context: Context,
    parameters: WorkerParameters,
    private val topicSynchronizer: TopicSynchronizer,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = when (topicSynchronizer.reconcile()) {
        is PekResult.Success -> Result.success()

        // Never "failure", because that would be the end of it.
        is PekResult.Failure -> Result.retry()
    }
}
