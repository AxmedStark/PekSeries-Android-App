package az.pekstudios.pekseries.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.flatMap
import az.pekstudios.pekseries.core.domain.map
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import az.pekstudios.pekseries.core.domain.repository.SubscriptionRepository
import az.pekstudios.pekseries.core.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeleteAccountUiState(
    val isOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val error: DataError? = null,
)

/** Belongs to the app and not to a screen, because the screens are gone as soon as the account is. */
@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val subscriptionRepository: SubscriptionRepository,
    private val userProfileRepository: UserProfileRepository,
    private val googleAccountPicker: GoogleAccountPicker,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeleteAccountUiState())
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    fun open() {
        _uiState.value = DeleteAccountUiState(isOpen = true)
    }

    fun close() {
        if (_uiState.value.isDeleting) return
        _uiState.value = DeleteAccountUiState()
    }

    /** [activityContext] is what Google's account picker opens on top of; it is not kept. */
    fun deleteAccount(activityContext: Context) {
        if (_uiState.value.isDeleting) return
        _uiState.value = DeleteAccountUiState(isOpen = true, isDeleting = true)

        // Asked for now, because nobody is signed in once the account is gone.
        val userId = authRepository.userIdNow()

        viewModelScope.launch {
            val result = googleAccountPicker.pickIdToken(activityContext).flatMap { idToken ->
                // No token means that the user closed the picker, so nothing is deleted.
                if (idToken == null) PekResult.Success(false) else deleteConfirmed(idToken).map { true }
            }

            when (result) {
                is PekResult.Failure -> _uiState.value = DeleteAccountUiState(isOpen = true, error = result.error)
                is PekResult.Success -> if (result.data) clearPhone(userId) else open()
            }
        }
    }

    /** The account goes last: without it nobody could delete the subscriptions, and with it the user can try again. */
    private suspend fun deleteConfirmed(idToken: String): PekResult<Unit> = authRepository.confirmAccount(idToken)
        .flatMap { subscriptionRepository.deleteAll() }
        .flatMap { authRepository.deleteAccount() }

    private suspend fun clearPhone(deletedUserId: String?) {
        userProfileRepository.clearLocalData()
        deletedUserId?.let { userProfileRepository.deleteNotificationHistory(it) }
        _uiState.value = DeleteAccountUiState()

        // Last, because it can take a moment and the login screen is already up.
        googleAccountPicker.forgetAccount()
    }
}
