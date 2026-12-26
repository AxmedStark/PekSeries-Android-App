package az.pekstudios.pekseries.feature.auth

import android.content.Context
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import az.pekstudios.pekseries.core.testing.repository.FakeAuthRepository
import az.pekstudios.pekseries.core.testing.repository.FakeTopicSynchronizer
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
    private val topics = FakeTopicSynchronizer()
    private val profile = FakeUserProfileRepository()

    private val googleAccounts = FakeGoogleAccountPicker()
    private val activity = mockk<Context>()

    private fun viewModel() = LoginViewModel(auth, topics, profile, googleAccounts)

    @Test
    fun `the token of the chosen Google account signs in`() = runTest {
        googleAccounts.result = PekResult.Success("token-1")
        val vm = viewModel()

        vm.signInWithGoogle(activity)

        assertThat(auth.googleCalls).containsExactly("token-1")
        assertThat(vm.uiState.value.isSubmitting).isFalse()
    }

    @Test
    fun `closing the Google picker leaves the login screen as it was`() = runTest {
        googleAccounts.result = PekResult.Success(null)
        val vm = viewModel()

        vm.signInWithGoogle(activity)

        assertThat(googleAccounts.pickCount).isEqualTo(1)
        assertThat(auth.googleCalls).isEmpty()
        assertThat(vm.uiState.value).isEqualTo(LoginUiState())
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
    fun `trying again clears the last error`() = runTest {
        googleAccounts.result = PekResult.Failure(DataError.Network)
        val vm = viewModel()
        vm.signInWithGoogle(activity)
        assertThat(vm.uiState.value.error).isNotNull()

        googleAccounts.closed = CompletableDeferred()
        vm.signInWithGoogle(activity)

        assertThat(vm.uiState.value.error).isNull()
    }

    @Test
    fun `the button is off while the Google picker is open`() = runTest {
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

    /** The list comes back when the same account signs in again. */
    @Test
    fun `signing out keeps the notification history`() = runTest {
        auth.setSignedIn(true)

        viewModel().logout()

        assertThat(profile.deletedHistories).isEmpty()
    }

    /** After signing out nobody may read the subscriptions, so it would be too late. */
    @Test
    fun `signing out ends the notifications of the account first`() = runTest {
        auth.setSignedIn(true)
        var wasSignedIn = false
        topics.beforeLeave = { wasSignedIn = auth.isSignedInNow() }

        viewModel().logout()

        assertThat(topics.leaveCallCount).isEqualTo(1)
        assertThat(wasSignedIn).isTrue()
    }
}
