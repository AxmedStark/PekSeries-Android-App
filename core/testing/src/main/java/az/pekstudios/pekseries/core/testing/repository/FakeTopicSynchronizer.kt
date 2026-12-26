package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer

class FakeTopicSynchronizer : TopicSynchronizer {

    /** Runs before the topics are left. */
    var beforeLeave: suspend () -> Unit = {}

    var leaveCallCount = 0

    var reconcileResult: PekResult<Unit> = PekResult.Success(Unit)
    var reconcileCallCount = 0

    override suspend fun reconcile(): PekResult<Unit> {
        reconcileCallCount++
        return reconcileResult
    }

    override suspend fun leave() {
        beforeLeave()
        leaveCallCount++
    }
}
