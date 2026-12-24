package az.pekstudios.pekseries.feature.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import timber.log.Timber
import javax.inject.Inject

internal class CredentialManagerAccountPicker @Inject constructor(private val credentialManager: CredentialManager) :
    GoogleAccountPicker {

    override suspend fun pickIdToken(activityContext: Context): PekResult<String?> {
        val option = GetSignInWithGoogleOption
            .Builder(activityContext.getString(R.string.default_web_client_id))
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()

        return try {
            readIdToken(credentialManager.getCredential(activityContext, request).credential)
        } catch (closed: GetCredentialCancellationException) {
            // Google also answers this way to some setup mistakes, so it leaves a trace.
            Timber.w(closed, "Google account picker closed")
            PekResult.Success(null)
        } catch (exception: GetCredentialException) {
            PekResult.Failure(exception.toDataError())
        }
    }

    override suspend fun forgetAccount() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (exception: ClearCredentialException) {
            // The user is already signed out of the app, so this must not get in the way.
            Timber.w(exception, "Forgetting the Google account failed")
        }
    }

    private fun readIdToken(credential: Credential): PekResult<String?> {
        if (credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return unexpected(IllegalStateException("Not a Google account: ${credential.type}"))
        }

        return try {
            PekResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } catch (exception: GoogleIdTokenParsingException) {
            unexpected(exception)
        }
    }

    private fun GetCredentialException.toDataError(): DataError = when (this) {
        is NoCredentialException,
        is GetCredentialProviderConfigurationException,
        is GetCredentialUnsupportedException,
        -> {
            Timber.w(this, "Google sign-in is unavailable")
            DataError.Auth.GoogleUnavailable
        }

        else -> unexpected(this).error
    }

    /** Nobody planned for this one, so it is worth a crash report. */
    private fun unexpected(exception: Exception): PekResult.Failure {
        Timber.e(exception, "Google account picker failed")
        return PekResult.Failure(DataError.Unknown(exception))
    }
}
