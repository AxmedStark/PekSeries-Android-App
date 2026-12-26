package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import az.pekstudios.pekseries.core.domain.repository.LoadFrom
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer
import az.pekstudios.pekseries.core.model.TvMazeId
import com.google.firebase.messaging.FirebaseMessaging
import timber.log.Timber
import javax.inject.Inject

/**
 * Topics belong to the registration token and not to the account, so a new
 * install, a new token and a sign-in all start without them.
 * `subscribeToTopic` is idempotent, so repeating it costs nothing.
 */
class FcmTopicSynchronizer @Inject constructor(
    private val authRepository: AuthRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val messaging: FirebaseMessaging,
) : TopicSynchronizer {

    override suspend fun reconcile(): PekResult<Unit> {
        // The sign-in brings the topics, so there is nothing to try again until then.
        if (!authRepository.isSignedInNow()) return PekResult.Success(Unit)

        return subscriptionRepository.syncTopics()
    }

    override suspend fun leave() {
        when (val saved = subscriptionRepository.getSubscribedIds(LoadFrom.Saved)) {
            // Not awaited, because that would hold up signing out while the phone is offline.
            is PekResult.Success -> saved.data.forEach { messaging.unsubscribeFromTopic(topicFor(it)) }

            is PekResult.Failure -> Timber.w("Notifications go on after signing out: %s", saved.error)
        }
    }
}

/** The push job sends to these names. */
internal fun topicFor(tvMazeId: TvMazeId): String = "show_" + tvMazeId.value
