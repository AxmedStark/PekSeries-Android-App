package az.pekstudios.pekseries.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.database.NotificationEntity
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val notificationDao: NotificationDao,
) : ViewModel() {

    /**
     * Those of the signed-in account.
     * `null` until they are read from the phone, so that the list is not called empty too early.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val notifications: StateFlow<List<NotificationEntity>?> = authRepository.userId
        .flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else notificationDao.getNotifications(userId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    fun clearNotifications() {
        val userId = authRepository.userIdNow() ?: return
        viewModelScope.launch { notificationDao.deleteNotifications(userId) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
