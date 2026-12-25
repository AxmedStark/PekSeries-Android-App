package az.pekstudios.pekseries.feature.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.database.NotificationDao
import az.pekstudios.pekseries.core.database.NotificationEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(private val notificationDao: NotificationDao) : ViewModel() {

    /** `null` until they are read from the phone, so that the list is not called empty too early. */
    val notifications: StateFlow<List<NotificationEntity>?> = notificationDao.getAllNotifications()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    fun clearNotifications() {
        viewModelScope.launch { notificationDao.deleteAllNotifications() }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
