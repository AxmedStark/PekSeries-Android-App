package az.pekstudios.pekseries.feature.auth

import android.content.Context
import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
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

class DeleteAccountViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository().apply { setSignedIn(true) }
    private val subscriptions = FakeSubscriptionRepository()
    private val profile = FakeUserProfileRepository()
    private val googleAccounts = FakeGoogleAccountPicker().apply { result = PekResult.Success("token-1") }
    private val activity = mockk<Context>()

    private val viewModel = DeleteAccountViewModel(auth, subscriptions, profile, googleAccounts)

    private val state get() = viewModel.uiState.value

    @Test
    fun `a confirmed user loses the subscriptions, the account and the data on the phone`() = runTest {
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(auth.confirmCalls).containsExactly("token-1")
        assertThat(subscriptions.deleteAllCallCount).isEqualTo(1)
        assertThat(auth.isSignedInNow()).isFalse()
        assertThat(profile.clearCallCount).isEqualTo(1)
        assertThat(profile.deletedHistories).containsExactly(FakeAuthRepository.USER_ID)
        assertThat(googleAccounts.forgetCount).isEqualTo(1)
        assertThat(state).isEqualTo(DeleteAccountUiState())
    }

    @Test
    fun `closing the Google picker deletes nothing and leaves the dialog open`() = runTest {
        googleAccounts.result = PekResult.Success(null)
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true))
        assertNothingIsDeleted()
    }

    @Test
    fun `another Google account deletes nothing`() = runTest {
        auth.confirmResult = PekResult.Failure(DataError.Auth.DifferentAccount)
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, error = DataError.Auth.DifferentAccount))
        assertNothingIsDeleted()
    }

    /** Without the account nobody could delete the subscriptions any more. */
    @Test
    fun `the account stays if its subscriptions could not be deleted`() = runTest {
        subscriptions.deleteAllResult = PekResult.Failure(DataError.Network)
        viewModel.open()

        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, error = DataError.Network))
        assertThat(auth.deleteCallCount).isEqualTo(0)
        assertThat(profile.clearCallCount).isEqualTo(0)
    }

    @Test
    fun `an account that could not be deleted can be deleted with a second try`() = runTest {
        auth.deleteResult = PekResult.Failure(DataError.Network)
        viewModel.open()
        viewModel.deleteAccount(activity)

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, error = DataError.Network))
        assertThat(auth.isSignedInNow()).isTrue()
        assertThat(profile.clearCallCount).isEqualTo(0)

        auth.deleteResult = PekResult.Success(Unit)
        viewModel.deleteAccount(activity)

        assertThat(auth.isSignedInNow()).isFalse()
        assertThat(profile.clearCallCount).isEqualTo(1)
    }

    @Test
    fun `the dialog cannot be closed while the account is being deleted`() = runTest {
        val server = CompletableDeferred<Unit>()
        subscriptions.beforeDeleteAll = { server.await() }
        viewModel.open()
        viewModel.deleteAccount(activity)

        viewModel.close()

        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true, isDeleting = true))
        server.complete(Unit)
        assertThat(state).isEqualTo(DeleteAccountUiState())
    }

    /** The button is only disabled once the screen is drawn again, which a fast second tap does not wait for. */
    @Test
    fun `a double tap asks for the account once`() = runTest {
        googleAccounts.closed = CompletableDeferred()
        viewModel.open()

        viewModel.deleteAccount(activity)
        viewModel.deleteAccount(activity)

        assertThat(googleAccounts.pickCount).isEqualTo(1)
    }

    @Test
    fun `an error is gone when the dialog is opened again`() = runTest {
        auth.confirmResult = PekResult.Failure(DataError.Network)
        viewModel.open()
        viewModel.deleteAccount(activity)

        viewModel.close()
        assertThat(state).isEqualTo(DeleteAccountUiState())

        viewModel.open()
        assertThat(state).isEqualTo(DeleteAccountUiState(isOpen = true))
    }

    private fun assertNothingIsDeleted() {
        assertThat(subscriptions.deleteAllCallCount).isEqualTo(0)
        assertThat(auth.deleteCallCount).isEqualTo(0)
        assertThat(profile.clearCallCount).isEqualTo(0)
        assertThat(profile.deletedHistories).isEmpty()
        assertThat(googleAccounts.forgetCount).isEqualTo(0)
    }
}
