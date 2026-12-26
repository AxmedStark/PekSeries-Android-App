package az.pekstudios.pekseries.core.testing.repository

import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer

class FakeTopicSynchronizer : TopicSynchronizer {

    /** Runs before the topics are left. */
    var beforeLeave: suspend () -> Unit = {}

    var leaveCallCount = 0

    override fun start() = Unit

    override suspend fun reconcile() = Unit

    override suspend fun leave() {
        beforeLeave()
        leaveCallCount++
    }
}
