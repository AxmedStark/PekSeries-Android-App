package az.pekstudios.pekseries.feature.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.flatMap
import az.pekstudios.pekseries.core.domain.repository.AuthRepository
import az.pekstudios.pekseries.core.domain.repository.TopicSynchronizer
import az.pekstudios.pekseries.core.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(val isSubmitting: Boolean = false, val error: DataError? = null)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val topicSynchronizer: TopicSynchronizer,
    private val userProfileRepository: UserProfileRepository,
    private val googleAccountPicker: GoogleAccountPicker,
) : ViewModel() {

    /**
     * Driven by an auth state listener. The previous implementation read
     * auth.currentUser once at construction, so the flag could drift from
     * reality after a token expiry.
     */
    val isUserLoggedIn: StateFlow<Boolean> = authRepository.isSignedIn
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            // Seeded synchronously: starting at false rendered the login
            // screen for a moment on every cold start.
            initialValue = authRepository.isSignedInNow(),
        )

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    /** [activityContext] is what Google's account picker opens on top of; it is not kept. */
    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.value = LoginUiState(isSubmitting = true)

            val result = googleAccountPicker.pickIdToken(activityContext).flatMap { idToken ->
                // No token means that the user closed the picker, which is fine.
                if (idToken == null) PekResult.Success(Unit) else authRepository.signInWithGoogle(idToken)
            }

            _uiState.value = LoginUiState(error = (result as? PekResult.Failure)?.error)
        }
    }

    fun logout() {
        viewModelScope.launch {
            // First, because nobody may read the subscriptions of the account after that.
            topicSynchronizer.leave()

            authRepository.signOut()

            // Nothing of this account may carry over to the next one.
            userProfileRepository.clearLocalData()

            _uiState.value = LoginUiState()

            // Last, because it can take a moment and the login screen is already up.
            googleAccountPicker.forgetAccount()
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
