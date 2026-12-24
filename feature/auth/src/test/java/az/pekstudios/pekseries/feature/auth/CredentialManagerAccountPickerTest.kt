package az.pekstudios.pekseries.feature.auth

import android.os.Bundle
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CredentialManagerAccountPickerTest {

    private val context = RuntimeEnvironment.getApplication()
    private val credentialManager = mockk<CredentialManager>()
    private val picker = CredentialManagerAccountPicker(credentialManager)

    // The library only accepts text that has the three parts of a real token.
    private val idToken = listOf("""{"alg":"none"}""", """{"sub":"1","email":"user@example.com"}""", "signature")
        .joinToString(".") { Base64.getUrlEncoder().withoutPadding().encodeToString(it.toByteArray()) }

    @Test
    fun `it opens the sign in with Google picker and gives the token of the chosen account`() = runTest {
        val request = slot<GetCredentialRequest>()
        coEvery { credentialManager.getCredential(context, capture(request)) } returns response(
            GoogleIdTokenCredential.Builder().setId("user@example.com").setIdToken(idToken).build(),
        )

        assertThat(picker.pickIdToken(context)).isEqualTo(PekResult.Success(idToken))

        val option = request.captured.credentialOptions.single() as GetSignInWithGoogleOption
        assertThat(option.serverClientId).isEqualTo(context.getString(R.string.default_web_client_id))
    }

    @Test
    fun `closing the picker is not an error`() = runTest {
        pickerThrows(GetCredentialCancellationException())

        assertThat(picker.pickIdToken(context)).isEqualTo(PekResult.Success(null))
    }

    @Test
    fun `a phone without Google Play services says that Google sign-in is unavailable`() = runTest {
        pickerThrows(GetCredentialProviderConfigurationException())

        assertThat(picker.pickIdToken(context)).isEqualTo(PekResult.Failure(DataError.Auth.GoogleUnavailable))
    }

    @Test
    fun `no usable Google account says that Google sign-in is unavailable`() = runTest {
        pickerThrows(NoCredentialException())

        assertThat(picker.pickIdToken(context)).isEqualTo(PekResult.Failure(DataError.Auth.GoogleUnavailable))
    }

    @Test
    fun `any other failure keeps its cause`() = runTest {
        val cause = GetCredentialUnknownException("broken")
        pickerThrows(cause)

        assertThat(picker.pickIdToken(context)).isEqualTo(PekResult.Failure(DataError.Unknown(cause)))
    }

    @Test
    fun `an answer that is not a Google account is a failure`() = runTest {
        coEvery { credentialManager.getCredential(context, any<GetCredentialRequest>()) } returns
            response(CustomCredential("something.else", Bundle()))

        val result = picker.pickIdToken(context) as PekResult.Failure

        assertThat(result.error).isInstanceOf(DataError.Unknown::class.java)
    }

    @Test
    fun `a Google answer without a readable token is a failure`() = runTest {
        coEvery { credentialManager.getCredential(context, any<GetCredentialRequest>()) } returns
            response(CustomCredential(GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL, Bundle()))

        val result = picker.pickIdToken(context) as PekResult.Failure

        assertThat(result.error).isInstanceOf(DataError.Unknown::class.java)
    }

    @Test
    fun `forgetting the account clears it in Credential Manager`() = runTest {
        coEvery { credentialManager.clearCredentialState(any()) } returns Unit

        picker.forgetAccount()

        coVerify(exactly = 1) { credentialManager.clearCredentialState(any<ClearCredentialStateRequest>()) }
    }

    @Test
    fun `forgetting the account does not fail when Credential Manager does`() = runTest {
        coEvery { credentialManager.clearCredentialState(any()) } throws ClearCredentialUnknownException()

        picker.forgetAccount()

        coVerify(exactly = 1) { credentialManager.clearCredentialState(any()) }
    }

    private fun pickerThrows(exception: GetCredentialException) {
        coEvery { credentialManager.getCredential(context, any<GetCredentialRequest>()) } throws exception
    }

    private fun response(credential: CustomCredential) = GetCredentialResponse(credential)
}
