package az.pekstudios.pekseries.core.work

import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.database.NotificationEntity
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import az.pekstudios.pekseries.core.model.TvMazeId
import timber.log.Timber
import javax.inject.Inject

/** Keeps the notifications that arrive, each for the account that was signed in. */
internal class NotificationHistory @Inject constructor(
    private val authRepository: AuthRepository,
    private val notificationDao: NotificationDao,
) {
    /**
     * @return `false` if nobody is signed in, so that the notification is not shown either: logging out
     * ends the topics, but a push that was already on its way still arrives.
     */
    suspend fun add(title: String, body: String, showId: TvMazeId?): Boolean {
        val userId = authRepository.userIdNow() ?: return false

        runCatching {
            notificationDao.insertNotification(
                NotificationEntity(accountId = userId, title = title, body = body, showId = showId?.value),
            )
        }.onFailure { Timber.e(it, "Failed to persist notification") }

        return true
    }
}
