package az.pekstudios.pekseries.feature.auth

import android.content.Context
import az.pekstudios.pekseries.core.domain.PekResult

/** Lets the user choose a Google account to sign in with. */
interface GoogleAccountPicker {

    /**
     * Opens Google's account picker on top of [activityContext] and gives the ID
     * token of the chosen account, or null if the user closed the picker.
     */
    suspend fun pickIdToken(activityContext: Context): PekResult<String?>

    /** Makes the picker ask again next time instead of reusing the last account. */
    suspend fun forgetAccount()
}
