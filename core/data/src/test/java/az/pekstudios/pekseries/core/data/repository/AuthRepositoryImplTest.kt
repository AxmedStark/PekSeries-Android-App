package az.pekstudios.pekseries.core.data.repository

import az.pekstudios.pekseries.core.domain.DataError
import az.pekstudios.pekseries.core.domain.PekResult
import com.google.android.gms.tasks.Tasks
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test

class AuthRepositoryImplTest {

    private val user = mockk<FirebaseUser>()
    private val auth = mockk<FirebaseAuth> { every { currentUser } returns user }
    private val repository = AuthRepositoryImpl(auth)

    @Test
    fun `the signed-in user is confirmed with their Google account`() = runTest {
        every { user.reauthenticate(any()) } returns Tasks.forResult(null)

        assertThat(repository.confirmAccount("token-1")).isEqualTo(PekResult.Success(Unit))

        // Signing in instead would let any other account in.
        verify(exactly = 0) { auth.signInWithCredential(any()) }
    }

    @Test
    fun `another Google account does not confirm the user`() = runTest {
        val mismatch = mockk<FirebaseAuthInvalidCredentialsException>(relaxed = true) {
            every { errorCode } returns "ERROR_USER_MISMATCH"
        }
        every { user.reauthenticate(any()) } returns Tasks.forException(mismatch)

        assertThat(repository.confirmAccount("token-1")).isEqualTo(PekResult.Failure(DataError.Auth.DifferentAccount))
    }

    @Test
    fun `the account of the signed-in user is deleted`() = runTest {
        every { user.delete() } returns Tasks.forResult(null)

        assertThat(repository.deleteAccount()).isEqualTo(PekResult.Success(Unit))

        verify(exactly = 1) { user.delete() }
    }

    @Test
    fun `an account that Firebase refuses to delete is a failure`() = runTest {
        val refused = mockk<FirebaseAuthRecentLoginRequiredException>(relaxed = true)
        every { user.delete() } returns Tasks.forException(refused)

        assertThat(repository.deleteAccount()).isEqualTo(PekResult.Failure(DataError.Auth.RequiresRecentLogin))
    }

    /** Reporting success would tell the user that their account is gone. */
    @Test
    fun `nothing is confirmed or deleted without a signed-in user`() = runTest {
        every { auth.currentUser } returns null

        assertThat(repository.confirmAccount("token-1")).isEqualTo(PekResult.Failure(DataError.Unauthenticated))
        assertThat(repository.deleteAccount()).isEqualTo(PekResult.Failure(DataError.Unauthenticated))
    }
}
