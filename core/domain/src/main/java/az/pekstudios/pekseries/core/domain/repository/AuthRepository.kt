package az.pekstudios.pekseries.core.domain.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {

    /**
     * Backed by an auth state listener, not a one-shot read of currentUser, so a
     * token expiry or a sign-out on another screen is reflected immediately.
     */
    val isSignedIn: Flow<Boolean>

    /** The id of the signed-in user, `null` if nobody is signed in. Another account has another id. */
    val userId: Flow<String?>

    /** The same for code that cannot wait. */
    fun userIdNow(): String?

    /**
     * The state that is already known synchronously, used as the initial value
     * of the UI's StateFlow.
     *
     * Without it the flow starts at `false` and the login screen is rendered for
     * a frame or two on every launch before the auth listener reports the real
     * state - a visible flash for an already-signed-in user.
     */
    fun isSignedInNow(): Boolean

    suspend fun signInWithGoogle(idToken: String): PekResult<Unit>

    suspend fun signOut()

    /**
     * Firebase deletes an account only shortly after its user has signed in, so
     * the user has to choose their Google account again before [deleteAccount].
     * Fails with [DataError.Auth.DifferentAccount] if it is another account.
     */
    suspend fun confirmAccount(idToken: String): PekResult<Unit>

    /**
     * Also signs the user out. Whatever they own has to be deleted before,
     * because nobody has access to it afterwards.
     */
    suspend fun deleteAccount(): PekResult<Unit>
}
