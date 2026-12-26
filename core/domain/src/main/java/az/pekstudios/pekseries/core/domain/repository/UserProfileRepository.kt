package az.pekstudios.pekseries.core.domain.repository

import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.model.UserProfile
import kotlinx.coroutines.flow.Flow

/**
 * The signed-in user's identity and local preferences.
 *
 * Display name and photo come from the auth provider by default, but a local
 * override wins when the user edits their profile. Storing the override locally
 * means it survives re-login without depending on the provider accepting a
 * profile update.
 */
interface UserProfileRepository {

    val profile: Flow<UserProfile>

    /** Passing null clears the override and restores the provider's value. */
    suspend fun updateDisplayName(name: String?): PekResult<Unit>

    suspend fun updatePhotoUri(uri: String?): PekResult<Unit>

    /**
     * Clears what this phone keeps of the account, so the next one does not
     * inherit it: name and photo. The notifications stay, because they belong to
     * their account and nobody else sees them.
     */
    suspend fun clearLocalData()

    /** For an account that was deleted, so nobody can sign in to see its notifications again. */
    suspend fun deleteNotificationHistory(userId: String)
}
