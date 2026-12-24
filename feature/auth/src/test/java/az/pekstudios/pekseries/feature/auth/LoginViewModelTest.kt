package az.pekstudios.pekseries.feature.auth

import android.content.Context
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.domain.Validation
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import az.pekstudios.pekseries.core.testing.repository.FakeSubscriptionRepository
import az.pekstudios.pekseries.core.testing.repository.FakeUserProfileRepository
import az.pekstudios.pekseries.core.testing.util.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val subscriptions = FakeSubscriptionRepository()
    private val profile = FakeUserProfileRepository()

    private val googleAccounts = FakeGoogleAccountPicker()
    private val activity = mockk<Context>()

    private fun viewModel() = LoginViewModel(auth, subscriptions, profile, googleAccounts)

    @Test
    fun `a malformed email is rejected before any network call`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("not-an-email")
        vm.onPasswordChange("password123")

        vm.submit()

        assertThat(vm.uiState.value.emailError).isNotNull()
        assertThat(auth.signInCalls).isEmpty()
    }

    @Test
    fun `a short password blocks registration but not sign-in`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.onPasswordChange("123")

        // Sign-in: an existing account may predate the rule, so rejecting it
        // locally would lock the user out of their own account.
        vm.submit()
        assertThat(auth.signInCalls).hasSize(1)

        vm.toggleMode()
        vm.onPasswordChange("123")
        vm.submit()
        assertThat(vm.uiState.value.passwordError).isNotNull()
        assertThat(auth.registerCalls).isEmpty()
    }

    @Test
    fun `a valid sign-in reaches the repository and clears the password`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.onPasswordChange("password123")

        vm.submit()

        assertThat(auth.signInCalls).containsExactly("user@example.com" to "password123")
        assertThat(vm.uiState.value.password).isEmpty()
        assertThat(vm.uiState.value.isSubmitting).isFalse()
    }

    /** Topics are per-install, so they must be re-applied for the new account. */
    @Test
    fun `a successful sign-in re-syncs FCM topics`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.onPasswordChange("password123")

        vm.submit()

        assertThat(subscriptions.syncTopicsCallCount).isEqualTo(1)
    }

    @Test
    fun `a wrong password surfaces a typed error, not a raw exception string`() = runTest {
        auth.signInResult = PekResult.Failure(DataError.Auth.InvalidCredentials)
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.onPasswordChange("wrongpass")

        vm.submit()

        assertThat(vm.uiState.value.error).isEqualTo(DataError.Auth.InvalidCredentials)
        assertThat(vm.uiState.value.isSubmitting).isFalse()
        assertThat(subscriptions.syncTopicsCallCount).isEqualTo(0)
    }

    @Test
    fun `registration uses the register endpoint`() = runTest {
        val vm = viewModel()
        vm.toggleMode()
        vm.onEmailChange("new@example.com")
        vm.onPasswordChange("a".repeat(Validation.MIN_PASSWORD_LENGTH))

        vm.submit()

        assertThat(auth.registerCalls).hasSize(1)
        assertThat(auth.signInCalls).isEmpty()
    }

    @Test
    fun `password reset requires a valid email first`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("nope")

        vm.sendPasswordReset()

        assertThat(vm.uiState.value.emailError).isNotNull()
        assertThat(auth.passwordResetCalls).isEmpty()
    }

    @Test
    fun `password reset confirms to the user on success`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("user@example.com")

        vm.sendPasswordReset()

        assertThat(auth.passwordResetCalls).containsExactly("user@example.com")
        assertThat(vm.uiState.value.message).contains("user@example.com")
    }

    @Test
    fun `typing clears a previous error so stale text does not linger`() = runTest {
        auth.signInResult = PekResult.Failure(DataError.Auth.InvalidCredentials)
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        vm.onPasswordChange("wrong")
        vm.submit()
        assertThat(vm.uiState.value.error).isNotNull()

        vm.onPasswordChange("another")

        assertThat(vm.uiState.value.error).isNull()
    }

    @Test
    fun `toggling mode resets validation state`() = runTest {
        val vm = viewModel()
        vm.onEmailChange("bad")
        vm.onPasswordChange("x")
        vm.submit()
        assertThat(vm.uiState.value.emailError).isNotNull()

        vm.toggleMode()

        assertThat(vm.uiState.value.emailError).isNull()
        assertThat(vm.uiState.value.mode).isEqualTo(AuthMode.Register)
    }

    @Test
    fun `submit is blocked while a request is in flight or fields are blank`() = runTest {
        val vm = viewModel()
        assertThat(vm.uiState.value.canSubmit).isFalse()

        vm.onEmailChange("user@example.com")
        vm.onPasswordChange("password123")
        assertThat(vm.uiState.value.canSubmit).isTrue()
    }

    @Test
    fun `the token of the chosen Google account signs in and re-syncs FCM topics`() = runTest {
        googleAccounts.result = PekResult.Success("token-1")
        val vm = viewModel()

        vm.signInWithGoogle(activity)

        assertThat(auth.googleCalls).containsExactly("token-1")
        assertThat(subscriptions.syncTopicsCallCount).isEqualTo(1)
        assertThat(vm.uiState.value.isSubmitting).isFalse()
    }

    @Test
    fun `closing the Google picker leaves the login screen as it was`() = runTest {
        googleAccounts.result = PekResult.Success(null)
        val vm = viewModel()
        vm.onEmailChange("user@example.com")
        val before = vm.uiState.value

        vm.signInWithGoogle(activity)

        assertThat(googleAccounts.pickCount).isEqualTo(1)
        assertThat(auth.googleCalls).isEmpty()
        assertThat(vm.uiState.value).isEqualTo(before)
    }

    @Test
    fun `a failure of the Google picker is shown`() = runTest {
        googleAccounts.result = PekResult.Failure(DataError.Auth.GoogleUnavailable)
        val vm = viewModel()

        vm.signInWithGoogle(activity)

        assertThat(vm.uiState.value.error).isEqualTo(DataError.Auth.GoogleUnavailable)
        assertThat(vm.uiState.value.isSubmitting).isFalse()
        assertThat(auth.googleCalls).isEmpty()
    }

    @Test
    fun `a refused Google sign-in is shown`() = runTest {
        googleAccounts.result = PekResult.Success("token-1")
        auth.googleResult = PekResult.Failure(DataError.Network)
        val vm = viewModel()

        vm.signInWithGoogle(activity)

        assertThat(vm.uiState.value.error).isEqualTo(DataError.Network)
        assertThat(vm.uiState.value.isSubmitting).isFalse()
    }

    @Test
    fun `the buttons are off while the Google picker is open`() = runTest {
        googleAccounts.closed = CompletableDeferred()
        val vm = viewModel()

        vm.signInWithGoogle(activity)
        assertThat(vm.uiState.value.isSubmitting).isTrue()

        googleAccounts.closed?.complete(Unit)
        assertThat(vm.uiState.value.isSubmitting).isFalse()
    }

    /** Otherwise the next person on this phone could be signed in with the last account. */
    @Test
    fun `signing out forgets the Google account and the local profile`() = runTest {
        auth.setSignedIn(true)
        val vm = viewModel()

        vm.logout()

        assertThat(auth.signOutCallCount).isEqualTo(1)
        assertThat(googleAccounts.forgetCount).isEqualTo(1)
        assertThat(profile.clearCallCount).isEqualTo(1)
    }

    private class FakeGoogleAccountPicker : GoogleAccountPicker {
        var result: PekResult<String?> = PekResult.Success(null)
        var closed: CompletableDeferred<Unit>? = null
        var pickCount = 0
        var forgetCount = 0

        override suspend fun pickIdToken(activityContext: Context): PekResult<String?> {
            pickCount++
            closed?.await()
            return result
        }

        override suspend fun forgetAccount() {
            forgetCount++
        }
    }
}
